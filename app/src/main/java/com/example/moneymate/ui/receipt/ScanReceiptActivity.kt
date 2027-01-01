package com.example.moneymate.ui.receipt

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.data.ScanProblem
import com.example.moneymate.databinding.ActivityScanReceiptBinding
import com.example.moneymate.databinding.ItemBillMenuBinding
import com.example.moneymate.model.BillItem
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.Category
import com.example.moneymate.model.Receipt
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.example.moneymate.model.resolve
import com.example.moneymate.model.withReceipt
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.onMoneyChanged
import com.example.moneymate.ui.common.showMoney
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.ui.lock.LockedScreen
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.splitbill.BillFormActivity
import com.example.moneymate.ui.splitbill.showPrice
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money
import com.example.moneymate.util.enableThemedEdgeToEdge
import com.example.moneymate.util.padForSystemBars
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Date

/** Memfoto struk, memeriksa hasil bacaannya, lalu menyimpannya atau membaginya dengan teman. */
class ScanReceiptActivity : AppCompatActivity(), LockedScreen {

    private lateinit var binding: ActivityScanReceiptBinding
    private val viewModel: ScanReceiptViewModel by viewModels()
    private val profileViewModel: ProfileViewModel by viewModels()
    private val transactionViewModel: TransactionViewModel by viewModels()

    /** Dibuka dari formulir split bill, jadi hasilnya dikirim kembali ke sana. */
    private val isForBill: Boolean
        get() = intent.getBooleanExtra(EXTRA_FOR_BILL, false)

    private var categories: List<Category> = emptyList()
    private var shownItems: List<BillItem>? = null

    private val scanWithCamera =
        registerForActivityResult(StartIntentSenderForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                    ?.pages?.firstOrNull()?.imageUri?.let(viewModel::read)
            }
        }

    private val pickPhoto = registerForActivityResult(PickVisualMedia()) { uri ->
        uri?.let(viewModel::read)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableThemedEdgeToEdge()
        binding = ActivityScanReceiptBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars()

        // Isi kolom ditampilkan lebih dulu, supaya listener tidak menghapus isi struk.
        viewModel.receipt.value?.let(::renderReceipt)
        setupListeners()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(viewModel.receipt, viewModel.status, ::Pair)
                        .collect { (receipt, status) -> render(receipt, status) }
                }
                launch { transactionViewModel.categories.collect(::renderCategories) }
                launch { profileViewModel.profile.collect(::renderButtons) }
            }
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        onBackPressedDispatcher.addCallback(this) { confirmDiscard() }

        binding.btnCamera.setOnClickListener { withConsent(::openCamera) }
        binding.btnPickPhoto.setOnClickListener {
            withConsent { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
        }
        binding.btnRetry.setOnClickListener { viewModel.retry() }

        binding.etShop.doAfterTextChanged { viewModel.update { copy(shop = it.toString()) } }
        binding.etDate.setOnClickListener { pickDate() }
        binding.acCategory.setOnItemClickListener { _, _, position, _ ->
            viewModel.categoryId = categories[position].id
        }
        binding.btnAddItem.setOnClickListener { ReceiptItemSheet.show(supportFragmentManager) }
        binding.etDiscount.onMoneyChanged { viewModel.update { copy(discount = it) } }
        binding.etService.onMoneyChanged { viewModel.update { copy(service = it) } }
        binding.etTax.onMoneyChanged { viewModel.update { copy(tax = it) } }
        binding.etTotal.onMoneyChanged { viewModel.update { copy(total = it) } }
        binding.tilTotal.clearErrorOnInput()
        binding.btnUseItemsTotal.setOnClickListener {
            viewModel.update { copy(total = itemsTotal) }
        }

        binding.btnSaveExpense.setOnClickListener { saveExpense() }
        binding.btnSplit.setOnClickListener { split() }
        binding.btnUseForBill.setOnClickListener { returnToBill() }

        // Pemilih tanggal bisa masih terbuka setelah layar diputar.
        @Suppress("UNCHECKED_CAST")
        (supportFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<Long>)
            ?.let(::listenToPicker)
    }

    private fun withConsent(action: () -> Unit) {
        if (viewModel.hasConsent) {
            action()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.scan_consent_title)
            .setMessage(R.string.scan_consent_message)
            .setPositiveButton(R.string.agree) { _, _ ->
                viewModel.hasConsent = true
                action()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Kameranya disediakan Google Play services, jadi MoneyMate tidak perlu izin kamera. */
    private fun openCamera() {
        val options = GmsDocumentScannerOptions.Builder()
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setPageLimit(1)
            .setGalleryImportAllowed(true)
            .build()
        GmsDocumentScanning.getClient(options).getStartScanIntent(this)
            .addOnSuccessListener(this) {
                scanWithCamera.launch(IntentSenderRequest.Builder(it).build())
            }
            // Misalnya HP dengan RAM kecil. Memilih foto dari galeri tetap bisa dipakai.
            .addOnFailureListener(this) {
                Toast.makeText(this, R.string.error_camera_unavailable, Toast.LENGTH_LONG).show()
            }
    }

    private fun render(receipt: Receipt?, status: ScanStatus) {
        binding.groupStart.isVisible = receipt == null && !status.isReading
        binding.groupReading.isVisible = status.isReading
        binding.groupReceipt.isVisible = receipt != null && !status.isReading
        binding.tvScanProblem.isVisible = status.problem != null
        status.problem?.let { binding.tvScanProblem.setText(it.messageRes) }
        binding.btnRetry.isVisible = viewModel.canRetry
        receipt?.let(::renderReceipt)
    }

    private fun renderReceipt(receipt: Receipt) {
        if (binding.etShop.text.toString() != receipt.shop) binding.etShop.setText(receipt.shop)
        binding.etDate.setText(Dates.fullDayLabel(receipt.date))
        renderItems(receipt.items)
        binding.etDiscount.showMoney(receipt.discount)
        binding.etService.showMoney(receipt.service)
        binding.etTax.showMoney(receipt.tax)
        binding.etTotal.showMoney(receipt.total)

        binding.groupDifference.isVisible = receipt.difference != 0L
        binding.tvDifference.text = getString(
            R.string.receipt_difference,
            Money.format(receipt.itemsTotal),
            Money.format(receipt.total)
        )
        binding.btnUseItemsTotal.isVisible = receipt.itemsTotal > 0
    }

    private fun renderItems(items: List<BillItem>) {
        if (items == shownItems) return
        shownItems = items
        binding.tvNoItems.isVisible = items.isEmpty()
        binding.listItems.removeAllViews()
        items.forEachIndexed { index, item ->
            val row = ItemBillMenuBinding.inflate(layoutInflater, binding.listItems, true)
            row.showPrice(item)
            row.tvItemEaters.isVisible = false
            row.root.setOnClickListener { ReceiptItemSheet.show(supportFragmentManager, index) }
        }
    }

    private fun renderCategories(all: List<Category>) {
        categories = all.filter { it.kind == TransactionType.EXPENSE }
        if (categories.isEmpty()) return
        if (viewModel.categoryId.isEmpty()) viewModel.categoryId = categories.first().id
        binding.acCategory.setSimpleItems(categories.map(::label).toTypedArray())
        binding.acCategory.setText(label(all.resolve(viewModel.categoryId)), false)
    }

    private fun label(category: Category): String =
        getString(R.string.category_with_icon, category.icon, category.name)

    private fun renderButtons(profile: UserProfile?) {
        binding.tilCategory.isVisible = !isForBill
        binding.btnSaveExpense.isVisible = !isForBill
        binding.btnSplit.isVisible = !isForBill && profile?.role == UserRole.VIP
        binding.btnUseForBill.isVisible = isForBill
    }

    private fun pickDate() {
        val receipt = viewModel.receipt.value ?: return
        val today = Dates.toPickerMillis(Date())
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.pick_date)
            .setSelection(Dates.toPickerMillis(receipt.date))
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setEnd(today)
                    .setValidator(DateValidatorPointBackward.before(today))
                    .build()
            )
            .build()
        listenToPicker(picker)
        picker.showOnce(supportFragmentManager, TAG_DATE)
    }

    private fun listenToPicker(picker: MaterialDatePicker<Long>) {
        picker.addOnPositiveButtonClickListener {
            viewModel.update { copy(date = Dates.fromPickerMillis(it, timeOfDay = date)) }
        }
    }

    /** Null jika totalnya belum benar, dan pesannya sudah ditampilkan. */
    private fun checkedReceipt(): Receipt? {
        val receipt = viewModel.receipt.value ?: return null
        val error = amountError(receipt.total)
        binding.tilTotal.error = error?.let(::getString)
        return receipt.takeIf { error == null }
    }

    private fun saveExpense() {
        // Kategori belum ada selama profil belum terbaca.
        if (checkedReceipt() == null || viewModel.categoryId.isEmpty()) return
        viewModel.saveAsExpense()
        Toast.makeText(this, R.string.transaction_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun split() {
        val receipt = checkedReceipt() ?: return
        val name = profileViewModel.profile.value?.name ?: return
        val bill = SplitBill(
            date = receipt.date,
            categoryId = viewModel.categoryId,
            people = listOf(BillPerson(BillPerson.OWNER_ID, name))
        )
        BillFormActivity.start(this, bill.withReceipt(receipt))
        finish()
    }

    private fun returnToBill() {
        val receipt = checkedReceipt() ?: return
        setResult(RESULT_OK, Intent().putExtra(EXTRA_RECEIPT, receipt))
        finish()
    }

    private fun confirmDiscard() {
        if (viewModel.receipt.value == null) {
            finish()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.discard_receipt_title)
            .setMessage(R.string.discard_receipt_message)
            .setPositiveButton(R.string.close) { _, _ -> finish() }
            .setNeutralButton(R.string.scan_again) { _, _ -> viewModel.startOver() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    @get:StringRes
    private val ScanProblem.messageRes: Int
        get() = when (this) {
            ScanProblem.BAD_PHOTO -> R.string.error_scan_bad_photo
            ScanProblem.NOT_A_RECEIPT -> R.string.error_scan_not_receipt
            ScanProblem.OFFLINE -> R.string.error_scan_offline
            ScanProblem.LIMIT_REACHED -> R.string.error_scan_limit
            ScanProblem.BUSY -> R.string.error_scan_busy
            ScanProblem.REJECTED -> R.string.error_scan_rejected
        }

    companion object {
        private const val TAG_DATE = "receipt_date"
        private const val EXTRA_FOR_BILL = "for_bill"
        private const val EXTRA_RECEIPT = "receipt"

        fun start(context: Context) {
            context.startActivity(Intent(context, ScanReceiptActivity::class.java))
        }

        internal fun intentForBill(context: Context): Intent =
            Intent(context, ScanReceiptActivity::class.java).putExtra(EXTRA_FOR_BILL, true)

        internal fun receiptFrom(intent: Intent?): Receipt? = intent?.let {
            IntentCompat.getSerializableExtra(it, EXTRA_RECEIPT, Receipt::class.java)
        }
    }
}

/** Meminta satu struk untuk split bill yang sedang diisi. Null jika dibatalkan. */
class ScanForBill : ActivityResultContract<Unit, Receipt?>() {

    override fun createIntent(context: Context, input: Unit): Intent =
        ScanReceiptActivity.intentForBill(context)

    override fun parseResult(resultCode: Int, intent: Intent?): Receipt? =
        ScanReceiptActivity.receiptFrom(intent).takeIf { resultCode == Activity.RESULT_OK }
}
