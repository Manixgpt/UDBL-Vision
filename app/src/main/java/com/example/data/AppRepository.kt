package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class AppRepository(private val db: AppDatabase) {
    val studentDao = db.studentDao()
    val paymentDao = db.paymentDao()
    val resultDao = db.academicResultDao()
    val recourseDao = db.recourseDao()
    val scheduleDao = db.scheduleDao()
    val chatDao = db.chatDao()
    val annonceDao = db.annonceDao()

    fun getProfileFlow(email: String): Flow<StudentProfile?> = studentDao.getProfileFlow(email)
    suspend fun getProfile(email: String): StudentProfile? = studentDao.getProfile(email)
    suspend fun insertProfile(profile: StudentProfile) = studentDao.insertProfile(profile)
    suspend fun updateProfile(profile: StudentProfile) = studentDao.updateProfile(profile)

    val allPayments: Flow<List<Payment>> = paymentDao.getAllPaymentsFlow()
    suspend fun insertPayment(payment: Payment) = paymentDao.insertPayment(payment)

    val allResults: Flow<List<AcademicResult>> = resultDao.getAllResultsFlow()
    suspend fun insertResults(results: List<AcademicResult>) = resultDao.insertResults(results)

    val allRecourses: Flow<List<Recourse>> = recourseDao.getAllRecoursesFlow()
    suspend fun insertRecourse(recourse: Recourse) = recourseDao.insertRecourse(recourse)

    val allSchedules: Flow<List<ScheduleItem>> = scheduleDao.getAllSchedulesFlow()
    suspend fun insertSchedules(schedules: List<ScheduleItem>) = scheduleDao.insertSchedules(schedules)

    val chatMessages: Flow<List<ChatMessage>> = chatDao.getAllMessagesFlow()
    suspend fun insertMessage(message: ChatMessage) = chatDao.insertMessage(message)

    val allAnnonces: Flow<List<Annonce>> = annonceDao.getAllAnnoncesFlow()
    suspend fun insertAnnonce(annonce: Annonce) = annonceDao.insertAnnonce(annonce)

    // Prepopulate offline database with realistic academic data if empty
    suspend fun prepopulateIfEmpty() {
        val sList = allSchedules.first()
        if (sList.isEmpty()) {
            val defaultSchedules = listOf(
                ScheduleItem(dayOfWeek = "Lundi", courseName = "Compilation & Traducteurs", professor = "Prof. Mukendi", classroom = "Auditoire A1", timeSlot = "08:15 - 10:45"),
                ScheduleItem(dayOfWeek = "Lundi", courseName = "Recherche Opérationnelle", professor = "Dr. Kabamba", classroom = "Auditoire A1", timeSlot = "11:00 - 13:30"),
                ScheduleItem(dayOfWeek = "Mardi", courseName = "Génie Logiciel II", professor = "Prof. Kasongo", classroom = "Auditoire A1", timeSlot = "08:15 - 10:45"),
                ScheduleItem(dayOfWeek = "Mardi", courseName = "Sécurité Informatique", professor = "Prof. Mwamba", classroom = "Labo Réseau", timeSlot = "14:00 - 16:30"),
                ScheduleItem(dayOfWeek = "Mercredi", courseName = "Intelligence Artificielle", professor = "Dr. Ilunga", classroom = "Auditoire A1", timeSlot = "08:15 - 10:45"),
                ScheduleItem(dayOfWeek = "Jeudi", courseName = "Développement d'Applications Mobiles", professor = "Prof. Tshimanga", classroom = "Labo Mobile", timeSlot = "11:00 - 13:30"),
                ScheduleItem(dayOfWeek = "Vendredi", courseName = "Éthique Professionnelle", professor = "Mme. Kahinga", classroom = "Auditoire A1", timeSlot = "08:15 - 10:45")
            )
            scheduleDao.insertSchedules(defaultSchedules)
        }

        val rList = allResults.first()
        if (rList.isEmpty()) {
            val defaultResults = listOf(
                AcademicResult(courseCode = "INF401", courseName = "Compilation & Algorithmique", grade = 16.5, credits = 5, professor = "Prof. Mukendi"),
                AcademicResult(courseCode = "INF402", courseName = "Systèmes Distribués", grade = 14.0, credits = 4, professor = "Dr. Kabamba"),
                AcademicResult(courseCode = "INF403", courseName = "Base de Données Avancées", grade = 11.5, credits = 4, professor = "Mme. Kahinga"),
                AcademicResult(courseCode = "INF404", courseName = "Génie Logiciel I", grade = 15.0, credits = 5, professor = "Prof. Kasongo"),
                AcademicResult(courseCode = "INF405", courseName = "Réseaux d'Entreprises", grade = 17.0, credits = 4, professor = "Prof. Mwamba")
            )
            resultDao.insertResults(defaultResults)
        }

        val aList = allAnnonces.first()
        if (aList.isEmpty()) {
            val defaultAnnonces = listOf(
                Annonce(
                    title = "Communiqué: Deuxième Tranche des Frais Académiques",
                    content = "Chers étudiants de l'UDBL, le comité de gestion rappelle que la date limite de paiement de la 2e tranche est fixée au 15 Juin 2026. Veuillez utiliser les canaux mobiles (M-Pesa, Airtel Money, Orange Money) intégrés dans l'application UDBL Vision pour éviter les files d'attente à la banque.",
                    dateString = "25 Mai 2026",
                    category = "Urgent"
                ),
                Annonce(
                    title = "Session d'Examens - Mi-Semestre",
                    content = "L'horaire officiel des examens de mi-semestre a été publié et synchronisé en mode hors-ligne. Veuillez vérifier vos dates respectives par auditoire.",
                    dateString = "22 Mai 2026",
                    category = "Académique"
                ),
                Annonce(
                    title = "Lancement de la Plateforme UDBL Vision",
                    content = "Nous sommes heureux de vous présenter l'application mobile officielle UDBL Vision pour faciliter votre parcours académique. Vous pouvez désormais chatter en direct avec nos agents administratifs pour soumettre vos revendications de notes de manière sûre et rapide.",
                    dateString = "20 Mai 2026",
                    category = "Général"
                )
            )
            annonceDao.insertAnnonces(defaultAnnonces)
        }

        val pList = allPayments.first()
        if (pList.isEmpty()) {
            val defaultPayments = listOf(
                Payment(
                    amount = 150.0,
                    currency = "USD",
                    walletType = "M-Pesa",
                    phoneNumber = "+243812345678",
                    paymentType = "Première Tranche Académique",
                    reference = "UDBL-MP-98741",
                    dateMillis = System.currentTimeMillis() - 86400000 * 5, // 5 days ago
                    isSynced = true
                ),
                Payment(
                    amount = 25.0,
                    currency = "USD",
                    walletType = "Airtel Money",
                    phoneNumber = "+243972345678",
                    paymentType = "Enrôlement Examens",
                    reference = "UDBL-AM-41002",
                    dateMillis = System.currentTimeMillis() - 86400000 * 2, // 2 days ago
                    isSynced = true
                )
            )
            for (p in defaultPayments) {
                paymentDao.insertPayment(p)
            }
        }

        val mList = chatMessages.first()
        if (mList.isEmpty()) {
            val defaultMessages = listOf(
                ChatMessage(sender = "ADMIN", content = "Bienvenue sur le service de chat en temps réel d'UDBL VISION. Posez-nous vos questions concernant vos cours, frais ou recours académiques !", dateMillis = System.currentTimeMillis() - 3600000),
                ChatMessage(sender = "STUDENT", content = "Bonjour, j'aimerais savoir si mon recours pour le cours de Compilation a été traité par le secrétariat de l'UDBL.", dateMillis = System.currentTimeMillis() - 1800000),
                ChatMessage(sender = "ADMIN", content = "Bonjour ! Oui, nous avons bien reçu votre recours. Les professeurs ont jusqu'à vendredi pour valider les fiches de notes corrigées. Vous recevrez une alerte de mise à jour s'il y a un changement.", dateMillis = System.currentTimeMillis() - 900000)
            )
            for (m in defaultMessages) {
                chatDao.insertMessage(m)
            }
        }
    }
}
