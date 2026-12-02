package com.example.rrf_lays.admin.qr

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.example.rrf_lays.databinding.BottomSheetQrBinding
import com.example.rrf_lays.util.QrUtils
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class QrBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetQrBinding? = null
    private val binding get() = _binding!!

    private var payload: String = ""
    private var title: String = ""
    private var subtitle: String = ""
    private var note: String = ""

    companion object {
        fun newInstance(payload: String, title: String, subtitle: String, note: String): QrBottomSheet {
            val fragment = QrBottomSheet()
            val args = Bundle().apply {
                putString("payload", payload)
                putString("title", title)
                putString("subtitle", subtitle)
                putString("note", note)
            }
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            payload = it.getString("payload", "")
            title = it.getString("title", "")
            subtitle = it.getString("subtitle", "")
            note = it.getString("note", "")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetQrBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvQrTitle.text = title
        binding.tvPayload.text = payload
        binding.tvNote.text = note

        val qrBitmap = QrUtils.createQR(payload)
        val labelBitmap = QrUtils.buildLabelBitmap(qrBitmap, title, subtitle)

        binding.imgQrCode.setImageBitmap(qrBitmap)

        binding.btnSimpanGaleri.setOnClickListener {
            val uri = QrUtils.saveBitmapToGallery(requireContext(), labelBitmap, "QR_${System.currentTimeMillis()}")
            if (uri != null) {
                Toast.makeText(requireContext(), "QR tersimpan di Galeri", Toast.LENGTH_SHORT).show()
                dismiss()
            } else {
                Toast.makeText(requireContext(), "Gagal menyimpan QR", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnBagikanCetak.setOnClickListener {
            QrUtils.shareBitmap(requireContext(), labelBitmap, title)
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
