package com.dsm.g7.flightsearchapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dsm.g7.flightsearchapp.data.local.AirportDao
import com.dsm.g7.flightsearchapp.data.local.AirportEntity
import com.dsm.g7.flightsearchapp.data.local.FavoriteDao
import com.dsm.g7.flightsearchapp.data.local.FavoriteEntity
import com.dsm.g7.flightsearchapp.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FlightsViewModel(
    private val airportDao: AirportDao,
    private val favoriteDao: FavoriteDao,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val airportSuggestions: StateFlow<List<AirportEntity>> = _searchQuery
        .debounce(300L)
        .flatMapLatest { query ->
            if (query.isBlank()) flowOf(emptyList())
            else airportDao.getAirportsByQuery(query)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _selectedAirport = MutableStateFlow<AirportEntity?>(null)
    val selectedAirport: StateFlow<AirportEntity?> = _selectedAirport.asStateFlow()

    val flights: StateFlow<List<AirportEntity>> = _selectedAirport
        .flatMapLatest { airport ->
            if (airport == null) flowOf(emptyList())
            else airportDao.getDestinationAirports(airport.iataCode)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val favorites: StateFlow<List<FavoriteEntity>> = favoriteDao.getFavorites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // Cargamos el query guardado al iniciar
    init {
        viewModelScope.launch {
            val savedQuery = preferencesRepository.searchQuery.first()
            if (savedQuery.isNotBlank()) {
                _searchQuery.value = savedQuery
                // Recuperamos el aeropuerto seleccionado si había un query guardado
                val airport = airportDao.getAirportByCode(savedQuery)
                _selectedAirport.value = airport
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) _selectedAirport.value = null
        viewModelScope.launch { preferencesRepository.saveSearchQuery(query) }
    }

    fun selectAirport(airport: AirportEntity) {
        _selectedAirport.value = airport
        _searchQuery.value = airport.iataCode
        viewModelScope.launch { preferencesRepository.saveSearchQuery(airport.iataCode) }
    }

    fun toggleFavorite(departure: AirportEntity, destination: AirportEntity) {
        viewModelScope.launch {
            val existing = favoriteDao.getFavoriteByRoute(
                departureCode = departure.iataCode,
                destinationCode = destination.iataCode
            )
            if (existing == null) {
                favoriteDao.insertFavorite(
                    FavoriteEntity(
                        departureCode = departure.iataCode,
                        destinationCode = destination.iataCode
                    )
                )
            } else {
                favoriteDao.deleteFavorite(existing)
            }
        }
    }

    class Factory(
        private val airportDao: AirportDao,
        private val favoriteDao: FavoriteDao,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FlightsViewModel(airportDao, favoriteDao, preferencesRepository) as T
    }
}