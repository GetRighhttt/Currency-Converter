package com.example.currencyconverterapp.presentation.view

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.example.currencyconverterapp.R
import com.example.currencyconverterapp.databinding.FragmentTitleBinding

/**
 * Displays the welcome screen and opens the calculator when the user taps Start.
 *
 * @author Stefan Bayne
 * @since 2022-10-25
 */
class TitleFragment : Fragment() {

    private var _binding: FragmentTitleBinding? = null
    private val binding get() = _binding

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentTitleBinding.inflate(inflater, container, false)

        binding!!.btnStart.apply {
            setOnClickListener {
                findNavController().navigate(R.id.action_titleFragment_to_currencyFragment)
            }
        }
        return binding!!.root
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}