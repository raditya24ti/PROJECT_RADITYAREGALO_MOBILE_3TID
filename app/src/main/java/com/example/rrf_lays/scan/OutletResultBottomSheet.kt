package com.example.rrf_lays.scan

import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.rrf_lays.data.model.Outlet
import com.example.rrf_lays.databinding.BottomSheetOutletResultBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class OutletResultBottomSheet(
    private val outlet: Outlet,
    private val onDismissAction: () -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetOutletResultBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetOutletResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvResultOutletNama.text = outlet.nama
        binding.tvResultOutletAlamat.text = outlet.alamat
        binding.tvResultOutletJam.text = "Jam Buka: ${outlet.jam_buka ?: "08.00 - 21.00"}"
        binding.tvResultOutletTelp.text = if (!outlet.no_telp.isNullOrBlank()) "Telp: ${outlet.no_telp}" else ""

        binding.btnLihatRute.setOnClickListener {
            val lat = outlet.latitude
            val lng = outlet.longitude
            val nama = outlet.nama
            val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng($nama)")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }

        binding.btnScanLagiOutlet.setOnClickListener {
            dismiss()
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        onDismissAction()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
