package com.nammapustaka.ui.leaderboard

import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.nammapustaka.adapter.LeaderboardAdapter
import com.nammapustaka.databinding.FragmentLeaderboardBinding
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory

class LeaderboardFragment : Fragment() {
    private var _b: FragmentLeaderboardBinding? = null
    private val b get() = _b!!
    private val vm: LibraryViewModel by activityViewModels { LibraryViewModelFactory(requireActivity().application) }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentLeaderboardBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        super.onViewCreated(view, s)
        val adapter = LeaderboardAdapter()
        b.recyclerLeaderboard.layoutManager = LinearLayoutManager(requireContext())
        b.recyclerLeaderboard.adapter = adapter
        vm.cloudLeaderboard.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            b.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
