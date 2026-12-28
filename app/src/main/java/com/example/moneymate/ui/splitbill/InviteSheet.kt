package com.example.moneymate.ui.splitbill

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.getSystemService
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import com.example.moneymate.R
import com.example.moneymate.databinding.SheetInviteBinding
import com.example.moneymate.model.BillInvite
import com.example.moneymate.model.SplitBill
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money
import com.example.moneymate.util.QrCode
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/** Kode QR untuk teman di dekat Anda, atau pesan untuk teman yang jauh. */
class InviteSheet : BottomSheetDialogFragment() {

    private var _binding: SheetInviteBinding? = null
    private val binding get() = _binding!!
    private val viewModel: BillDetailViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetInviteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        val billId = viewModel.billId
        val size = resources.getDimensionPixelSize(R.dimen.qr_size)
        binding.ivQr.setImageBitmap(QrCode.create(BillInvite.qrText(billId), size))
        binding.tvCode.text = billId
        binding.btnCopy.setOnClickListener { copy(billId) }
        binding.btnShare.setOnClickListener { viewModel.state.value?.bill?.let(::share) }
    }

    private fun copy(code: String) {
        val label = getString(R.string.bill_code)
        requireContext().getSystemService<ClipboardManager>()
            ?.setPrimaryClip(ClipData.newPlainText(label, code))
        // Mulai Android 13, sistem menampilkan pesannya sendiri.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), R.string.code_copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun share(bill: SplitBill) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, messageFor(bill))
        startActivity(Intent.createChooser(send, null))
    }

    private fun messageFor(bill: SplitBill): String {
        val shares = bill.people.joinToString("\n") { person ->
            val status = when {
                person.id == bill.payerId -> R.string.paid_the_bill
                bill.isSettled(person) -> R.string.paid
                else -> R.string.not_paid
            }
            getString(
                R.string.invite_person, person.name, Money.format(person.share), getString(status)
            )
        }
        return getString(
            R.string.invite_message,
            bill.shop,
            Dates.shortDayLabel(bill.date),
            Money.format(bill.total),
            shares,
            bill.id
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "invite"

        fun show(fragmentManager: FragmentManager) = InviteSheet().showOnce(fragmentManager, TAG)
    }
}
