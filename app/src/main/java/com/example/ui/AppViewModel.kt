package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    val repository = AppRepository(database)

    // User Session States
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentUserEmail = MutableStateFlow("")
    val currentUserEmail: StateFlow<String> = _currentUserEmail.asStateFlow()

    private val _biometricSetupEnabled = MutableStateFlow(false)
    val biometricSetupEnabled: StateFlow<Boolean> = _biometricSetupEnabled.asStateFlow()

    // Navigation State
    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // Preferences
    private val _selectedTheme = MutableStateFlow("System") // "System", "Clair", "Sombre"
    val selectedTheme: StateFlow<String> = _selectedTheme.asStateFlow()

    private val _dataSaverMode = MutableStateFlow(false)
    val dataSaverMode: StateFlow<Boolean> = _dataSaverMode.asStateFlow()

    private val _customPushAnnouncements = MutableStateFlow(true)
    val customPushAnnouncements: StateFlow<Boolean> = _customPushAnnouncements.asStateFlow()

    private val _customPushGrades = MutableStateFlow(true)
    val customPushGrades: StateFlow<Boolean> = _customPushGrades.asStateFlow()

    private val _customPushSchedule = MutableStateFlow(true)
    val customPushSchedule: StateFlow<Boolean> = _customPushSchedule.asStateFlow()

    // Live Database Flows
    val currentProfile: StateFlow<StudentProfile?> = _currentUserEmail
        .flatMapLatest { email ->
            if (email.isNotEmpty()) repository.getProfileFlow(email) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allPaymentsState: StateFlow<List<Payment>> = repository.allPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val academicResultsState: StateFlow<List<AcademicResult>> = repository.allResults
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recoursesState: StateFlow<List<Recourse>> = repository.allRecourses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduleState: StateFlow<List<ScheduleItem>> = repository.allSchedules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessagesState: StateFlow<List<ChatMessage>> = repository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val annoncesState: StateFlow<List<Annonce>> = repository.allAnnonces
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Run database pre-population
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
        }
    }

    fun setTab(tabIndex: Int) {
        _currentTab.value = tabIndex
    }

    fun login(email: String, simulateBiometrics: Boolean = false): Boolean {
        if (email.isEmpty()) return false
        viewModelScope.launch {
            var profile = repository.getProfile(email)
            if (profile == null) {
                // Initialize a default profile for the user
                profile = StudentProfile(
                    email = email,
                    name = "Mélanie Mwange",
                    matricule = "UDBL/INF/2026/0147",
                    promotion = "Licence 2 (L2)",
                    faculty = "Sciences Informatiques",
                    currentBalancePaid = 175.0,
                    totalFeesRequired = 500.0,
                    biometricEnabled = simulateBiometrics,
                    dataSaverEnabled = _dataSaverMode.value,
                    pushNotificationsEnabled = true
                )
                repository.insertProfile(profile)
            }
            _currentUserEmail.value = email
            _isLoggedIn.value = true
            _biometricSetupEnabled.value = profile.biometricEnabled
            _dataSaverMode.value = profile.dataSaverEnabled
        }
        return true
    }

    fun register(email: String, name: String, matricule: String, promo: String, faculty: String): Boolean {
        if (email.isEmpty() || name.isEmpty() || matricule.isEmpty()) return false
        viewModelScope.launch {
            val profile = StudentProfile(
                email = email,
                name = name,
                matricule = matricule,
                promotion = promo,
                faculty = faculty,
                currentBalancePaid = 0.0,
                totalFeesRequired = 500.0,
                biometricEnabled = false,
                dataSaverEnabled = false,
                pushNotificationsEnabled = true
            )
            repository.insertProfile(profile)
            _currentUserEmail.value = email
            _isLoggedIn.value = true
        }
        return true
    }

    fun updatePreferences(
        theme: String? = null,
        dataSaver: Boolean? = null,
        pushAnnouncements: Boolean? = null,
        pushGrades: Boolean? = null,
        pushSchedule: Boolean? = null,
        biometricSetup: Boolean? = null
    ) {
        viewModelScope.launch {
            theme?.let { _selectedTheme.value = it }
            dataSaver?.let {
                _dataSaverMode.value = it
                updateDatabaseProfile { copy(dataSaverEnabled = it) }
            }
            biometricSetup?.let {
                _biometricSetupEnabled.value = it
                updateDatabaseProfile { copy(biometricEnabled = it) }
            }
            pushAnnouncements?.let { _customPushAnnouncements.value = it }
            pushGrades?.let { _customPushGrades.value = it }
            pushSchedule?.let { _customPushSchedule.value = it }
        }
    }

    private suspend fun updateDatabaseProfile(transform: StudentProfile.() -> StudentProfile) {
        val email = _currentUserEmail.value
        if (email.isNotEmpty()) {
            repository.getProfile(email)?.let { current ->
                repository.updateProfile(current.transform())
            }
        }
    }

    fun logout() {
        _isLoggedIn.value = false
        _currentUserEmail.value = ""
        _currentTab.value = 0
    }

    // Process Academic Payment
    fun payFees(amount: Double, walletType: String, phone: String, paymentType: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            val reference = "UDBL-" + walletType.substring(0, 2).uppercase() + "-" + (10000..99999).random()
            val newPayment = Payment(
                amount = amount,
                currency = "USD",
                walletType = walletType,
                phoneNumber = phone,
                paymentType = paymentType,
                reference = reference,
                dateMillis = System.currentTimeMillis()
            )
            repository.insertPayment(newPayment)

            // Update user balance paid
            val email = _currentUserEmail.value
            if (email.isNotEmpty()) {
                repository.getProfile(email)?.let { current ->
                    val updated = current.copy(currentBalancePaid = current.currentBalancePaid + amount)
                    repository.updateProfile(updated)
                }
            }

            // Simulate immediate Push Notification for Payment success
            if (_customPushAnnouncements.value) {
                repository.insertAnnonce(
                     Annonce(
                         title = "Reçu de paiement généré ! 💳",
                         content = "Votre paiement de $amount USD pour '$paymentType' a été validé avec succès par $walletType (Réf: $reference).",
                         dateString = "A l'instant",
                         category = "Général"
                     )
                )
            }

            onComplete()
        }
    }

    // Submit Academic Recourse (Dispute)
    fun submitRecourse(courseCode: String, courseName: String, expectedGrade: String, explanation: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            val recourse = Recourse(
                courseCode = courseCode,
                courseName = courseName,
                expectedGrade = expectedGrade,
                explanation = explanation,
                status = "Soumis",
                dateMillis = System.currentTimeMillis(),
                studentEmail = _currentUserEmail.value
            )
            repository.insertRecourse(recourse)

            // Simulate instant Notification confirmation
            if (_customPushAnnouncements.value) {
                repository.insertAnnonce(
                    Annonce(
                        title = "Recours enregistré: $courseName 🎯",
                        content = "Votre réclamation concernant la note du cours $courseName ($courseCode) a bien été transmise à l'administration.",
                        dateString = "A l'instant",
                        category = "Académique"
                    )
                )
            }

            onComplete()
        }
    }

    // Post message to Live Chat with Admin Simulator
    fun sendChatMessage(content: String) {
        if (content.trim().isEmpty()) return
        viewModelScope.launch {
            val studentMessage = ChatMessage(
                sender = "STUDENT",
                content = content,
                dateMillis = System.currentTimeMillis(),
                isPending = false
            )
            repository.insertMessage(studentMessage)

            // Respond with Admin simulator after a short delay
            kotlinx.coroutines.delay(1200)

            val reply = when {
                content.contains("frais", ignoreCase = true) || content.contains("payer", ignoreCase = true) -> {
                    "Concernant les frais, tout paiement effectué par Mobile Money (M-Pesa, Airtel, Orange) s'enregistre immédiatement dans votre dossier académique locale."
                }
                content.contains("recours", ignoreCase = true) || content.contains("note", ignoreCase = true) || content.contains("reclamation", ignoreCase = true) -> {
                    "Les recours pour le semestre en cours sont traités à la fin de la semaine. Assurez-vous d'avoir rempli l'onglet 'Recours & Résultats' pour chaque note contestée."
                }
                content.contains("horaire", ignoreCase = true) || content.contains("calendrier", ignoreCase = true) || content.contains("cours", ignoreCase = true) -> {
                    "L'horaire de cours est mis à jour chaque lundi matin. Les informations restent accessibles en mode hors-ligne même sans connexion Internet."
                }
                else -> {
                    "Merci pour votre message. Un conseiller académique de l'UDBL répondra plus en détail de manière personnalisée sous peu."
                }
            }

            val adminMessage = ChatMessage(
                sender = "ADMIN",
                content = reply,
                dateMillis = System.currentTimeMillis(),
                isPending = false
            )
            repository.insertMessage(adminMessage)

            // Trigger customizable push notification for chat message if configured
            if (_customPushAnnouncements.value) {
                repository.insertAnnonce(
                    Annonce(
                        title = "Message d'administration reçu 💬",
                        content = reply,
                        dateString = "A l'instant",
                        category = "Général"
                    )
                )
            }
        }
    }
}
