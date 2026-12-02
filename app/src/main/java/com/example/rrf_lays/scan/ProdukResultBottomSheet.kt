package com.example.rrf_lays.scan

import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.rrf_lays.data.model.Produk
import com.example.rrf_lays.databinding.BottomSheetProdukResultBinding
import com.example.rrf_lays.util.Format.toRupiah
import com.example.rrf_lays.util.ImageLoader.loadGambar
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class ProdukResultBottomSheet(
    private val produk: Produk,
    private val onDismissAction: () -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetProdukResultBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetProdukResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.imgResultProduk.loadGambar(produk.gambar)
        binding.tvResultNama.text = produk.nama
        binding.tvResultBeratHarga.text = "${produk.berat} • ${produk.harga.toRupiah()}"
        binding.tvResultDeskripsi.text = produk.deskripsi ?: "Tidak ada deskripsi."

        val defaultShopee = "https://shopee.co.id/Rengginang-Sabit-Pekanbaru-i.974795943.22469073604"
        val link = if (!produk.link_shopee.isNullOrBlank()) produk.link_shopee else defaultShopee

        binding.btnPesanShopee.setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        }

        binding.btnScanLagiProduk.setOnClickListener {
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
