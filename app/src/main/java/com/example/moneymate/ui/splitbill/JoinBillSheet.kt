package com.example.moneymate.ui.splitbill

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.SheetJoinBillBinding
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch

/** Ikut split bill teman dengan memindai kode QR, atau menempelkan kodenya. */
class JoinBillSheet : BottomSheetDialogFragment() {

    private var _binding: SheetJoinBillBinding? = null
    private val binding get() = _binding!!
    private val viewModel: JoinBillViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetJoinBillBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        binding.btnScan.setOnClickListener { scan() }
        binding.btnJoin.setOnClickListener { viewModel.join(binding.etCode.text.toString()) }
        binding.etCode.doAfterTextChanged { viewModel.clearError() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    /** Kameranya dijalankan oleh Google Play services, jadi MoneyMate tidak perlu izin kamera. */
    private fun scan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(requireContext(), options).startScan()
            .addOnSuccessListener { viewModel.join(it.rawValue.orEmpty()) }
            .addOnFailureListener { viewModel.showError(R.string.error_scanner_unavailable) }
    }

    private fun render(state: JoinBillState) {
        binding.progressJoin.isVisible = state.isLoading
        binding.btnJoin.isEnabled = !state.isLoading
        binding.btnScan.isEnabled = !state.isLoading
        binding.tvJoinError.isVisible = state.error != null
        state.error?.let(binding.tvJoinError::setText)
        state.joinedBillId?.let {
            BillDetailActivity.start(requireContext(), it)
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "join_bill"

        fun show(fragmentManager: FragmentManager) = JoinBillSheet().showOnce(fragmentManager, TAG)
    }
}
