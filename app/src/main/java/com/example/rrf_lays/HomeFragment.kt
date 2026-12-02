package com.example.rrf_lays

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.rrf_lays.data.api.CatFactApiClient
import com.example.rrf_lays.data.api.PhotoApiClient
import com.example.rrf_lays.data.api.ProdukApiService
import com.example.rrf_lays.data.api.SupabaseClient
import com.example.rrf_lays.data.model.PhotoModel
import com.example.rrf_lays.databinding.FragmentHomeBinding
import com.example.rrf_lays.photo.PhotoAdapter
import com.example.rrf_lays.scan.ScanQrActivity
import com.example.rrf_lays.tutorial.TutorialMessageActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val produkApi by lazy { SupabaseClient.create<ProdukApiService>() }

    private var photosList: List<PhotoModel> = emptyList()

    companion object {
        private const val MODE_VERTICAL = 1
        private const val MODE_HORIZONTAL = 2
        private const val MODE_GRID = 3
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Banner Slider
        val imageList = listOf(
            R.drawable.original,
            R.drawable.cumi,
            R.drawable.bawang
        )
        val bannerAdapter = BannerAdapter(imageList)
        binding.viewPagerBanner.adapter = bannerAdapter
        binding.viewPagerBanner.setPageTransformer { page, position ->
            page.translationX = -position * (view.width * 0.1f)
        }

        // Scan QR Produk
        binding.btnScanQrProduk.setOnClickListener {
            val intent = Intent(requireContext(), ScanQrActivity::class.java)
            startActivity(intent)
        }

        // Fetch Produk & Cat Fact & Photos
        fetchProdukUnggulan()
        loadCatFact()
        loadPhoto()

        binding.btnRefresh.setOnClickListener {
            binding.tvCatFact.text = "Loading cat fact..."
            loadCatFact()
        }

        // Toggle Group for Gallery Modes
        binding.toggleGroupGallery.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                when (checkedId) {
                    R.id.btnModeVertical -> setGalleryMode(MODE_VERTICAL)
                    R.id.btnModeHorizontal -> setGalleryMode(MODE_HORIZONTAL)
                    R.id.btnModeGrid -> setGalleryMode(MODE_GRID)
                }
            }
        }
        setGalleryMode(MODE_VERTICAL)

        // Navigasi ke Katalog
        val navigateToKatalog = View.OnClickListener {
            val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav_view)
            bottomNav?.selectedItemId = R.id.katalog
        }
        binding.btnMasuk.setOnClickListener(navigateToKatalog)
        binding.tvLihatSemua.setOnClickListener(navigateToKatalog)

        // Tutorial
        binding.btnInfo.setOnClickListener {
            val intent = Intent(requireContext(), TutorialMessageActivity::class.java)
            startActivity(intent)
        }

        // Admin
        binding.btnAdmin.setOnClickListener {
            val intent = Intent(requireContext(), AuthActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loadCatFact() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = CatFactApiClient.apiService.getCatFact()
                if (_binding != null) {
                    binding.tvCatFact.text = "\"${response.fact}\""
                }
            } catch (_: Exception) {
                if (_binding != null) {
                    binding.tvCatFact.text = "Gagal mengambil fakta kucing."
                }
            }
        }
    }

    private fun loadPhoto() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                photosList = PhotoApiClient.apiService.getPhotos()
                if (_binding != null) {
                    setGalleryMode(MODE_VERTICAL)
                }
            } catch (_: Exception) {
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setGalleryMode(mode: Int) {
        val adapter = PhotoAdapter(photosList, mode == MODE_HORIZONTAL)
        when (mode) {
            MODE_VERTICAL -> {
                binding.rvGallery.layoutManager = LinearLayoutManager(requireContext())
            }
            MODE_HORIZONTAL -> {
                binding.rvGallery.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            }
            MODE_GRID -> {
                binding.rvGallery.layoutManager = GridLayoutManager(requireContext(), 2)
            }
        }
        binding.rvGallery.adapter = adapter
    }

    private fun fetchProdukUnggulan() {
        lifecycleScope.launch {
            try {
                val response = produkApi.getAll()
                if (response.isSuccessful) {
                    val listProduk = response.body() ?: emptyList()
                    val produkAdapter = ProdukAdapter(listProduk) { produk ->
                        val defaultShopee = "https://shopee.co.id/Rengginang-Sabit-Pekanbaru-i.974795943.22469073604"
                        val link = if (!produk.link_shopee.isNullOrBlank()) produk.link_shopee else defaultShopee
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                    }
                    binding.rvProdukUnggulan.apply {
                        layoutManager = GridLayoutManager(requireContext(), 2)
                        adapter = produkAdapter
                    }
                } else {
                    Toast.makeText(requireContext(), "Gagal memuat produk", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat produk", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
