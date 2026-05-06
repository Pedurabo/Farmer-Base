package com.example.farmerbase.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.farmerbase.models.ProduceListing
import com.example.farmerbase.repository.ListingRepository
import com.example.farmerbase.util.Resource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class BuyerViewModel(
    private val listingRepository: ListingRepository
) : ViewModel() {

    val listingsState: StateFlow<Resource<List<ProduceListing>>> = 
        listingRepository.getAvailableListings()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = Resource.Loading()
            )
}

class BuyerViewModelFactory(private val repository: ListingRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BuyerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BuyerViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
