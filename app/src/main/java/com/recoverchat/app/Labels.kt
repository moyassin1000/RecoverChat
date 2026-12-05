package com.recoverchat.app
object Labels {
    val languages=linkedMapOf("system" to "System / النظام","en" to "English","ar" to "العربية","fr" to "Français","de" to "Deutsch","es" to "Español","it" to "Italiano","tr" to "Türkçe","pt" to "Português","hi" to "हिन्दी","id" to "Bahasa Indonesia")
    private val codes=listOf("fr","de","es","it","tr","pt","hi","id")
    private val translations=mapOf(
      "History" to listOf("Historique","Verlauf","Historial","Cronologia","Geçmiş","Histórico","इतिहास","Riwayat"),
      "Notices" to listOf("Avis","Hinweise","Avisos","Avvisi","Bildirimler","Avisos","सूचनाएँ","Pemberitahuan"),
      "Media" to listOf("Médias","Medien","Multimedia","File multimediali","Medya","Multimédia","मीडिया","Media"),
      "Settings" to listOf("Paramètres","Einstellungen","Ajustes","Impostazioni","Ayarlar","Definições","सेटिंग्स","Pengaturan"),
      "Your private notification history" to listOf("Votre historique privé de notifications","Ihr privater Benachrichtigungsverlauf","Tu historial privado de notificaciones","La tua cronologia privata delle notifiche","Özel bildirim geçmişiniz","O seu histórico privado de notificações","आपका निजी सूचना इतिहास","Riwayat notifikasi pribadi Anda"),
      "Capture enabled" to listOf("Capture activée","Erfassung aktiv","Captura activada","Acquisizione attiva","Kayıt açık","Captura ativa","कैप्चर चालू","Perekaman aktif"),
      "Capture paused" to listOf("Capture en pause","Erfassung pausiert","Captura pausada","Acquisizione in pausa","Kayıt duraklatıldı","Captura em pausa","कैप्चर रुका है","Perekaman dijeda"),
      "Enable capture" to listOf("Activer la capture","Erfassung aktivieren","Activar captura","Attiva acquisizione","Kaydı etkinleştir","Ativar captura","कैप्चर चालू करें","Aktifkan perekaman"),
      "Pause capture" to listOf("Mettre en pause","Erfassung pausieren","Pausar captura","Sospendi acquisizione","Kaydı duraklat","Pausar captura","कैप्चर रोकें","Jeda perekaman"),
      "Stop capture" to listOf("Arrêter la capture","Erfassung stoppen","Detener captura","Ferma acquisizione","Kaydı durdur","Parar captura","कैप्चर बंद करें","Hentikan perekaman"),
      "Saved: " to listOf("Enregistrés : ","Gespeichert: ","Guardados: ","Salvati: ","Kaydedilen: ","Guardados: ","सहेजे गए: ","Tersimpan: "),
      "Notices: " to listOf("Avis : ","Hinweise: ","Avisos: ","Avvisi: ","Bildirimler: ","Avisos: ","सूचनाएँ: ","Pemberitahuan: "),
      "Notification permission is required." to listOf("L’accès aux notifications est requis.","Benachrichtigungszugriff erforderlich.","Se requiere acceso a notificaciones.","È richiesto l’accesso alle notifiche.","Bildirim erişimi gerekli.","É necessário acesso às notificações.","सूचना पहुँच आवश्यक है।","Akses notifikasi diperlukan."),
      "Search history" to listOf("Rechercher","Verlauf durchsuchen","Buscar historial","Cerca nella cronologia","Geçmişte ara","Pesquisar histórico","इतिहास खोजें","Cari riwayat"),
      "Favorites only" to listOf("Favoris uniquement","Nur Favoriten","Solo favoritos","Solo preferiti","Yalnız favoriler","Apenas favoritos","केवल पसंदीदा","Hanya favorit"),
      "No saved notifications yet" to listOf("Aucune notification enregistrée","Keine gespeicherten Benachrichtigungen","Aún no hay notificaciones guardadas","Nessuna notifica salvata","Henüz kayıtlı bildirim yok","Ainda sem notificações guardadas","अभी कोई सूचना नहीं","Belum ada notifikasi tersimpan"),
      "Deletion notice" to listOf("Avis de suppression","Löschhinweis","Aviso de eliminación","Avviso di eliminazione","Silme bildirimi","Aviso de eliminação","हटाने की सूचना","Pemberitahuan penghapusan"),
      "Delete local copy" to listOf("Supprimer la copie","Lokale Kopie löschen","Eliminar copia local","Elimina copia locale","Yerel kopyayı sil","Eliminar cópia local","स्थानीय प्रति हटाएँ","Hapus salinan lokal"),
      "Privacy & storage" to listOf("Confidentialité et stockage","Datenschutz und Speicher","Privacidad y almacenamiento","Privacy e archiviazione","Gizlilik ve depolama","Privacidade e armazenamento","गोपनीयता और संग्रहण","Privasi dan penyimpanan"),
      "Notification access" to listOf("Accès aux notifications","Benachrichtigungszugriff","Acceso a notificaciones","Accesso alle notifiche","Bildirim erişimi","Acesso às notificações","सूचना पहुँच","Akses notifikasi"),
      "Clear all saved data" to listOf("Effacer toutes les données","Alle gespeicherten Daten löschen","Borrar datos guardados","Elimina tutti i dati salvati","Tüm kayıtlı verileri sil","Apagar dados guardados","सभी सहेजे डेटा हटाएँ","Hapus semua data tersimpan"),
      "Device lock" to listOf("Verrouillage de l’appareil","Gerätesperre","Bloqueo del dispositivo","Blocco del dispositivo","Cihaz kilidi","Bloqueio do dispositivo","डिवाइस लॉक","Kunci perangkat"),
      "Cancel" to listOf("Annuler","Abbrechen","Cancelar","Annulla","İptal","Cancelar","रद्द करें","Batal"),
      "Erase" to listOf("Effacer","Löschen","Borrar","Elimina","Sil","Apagar","मिटाएँ","Hapus"),
      "Enable notification history?" to listOf("Activer l’historique des notifications ?","Benachrichtigungsverlauf aktivieren?","¿Activar historial de notificaciones?","Attivare la cronologia delle notifiche?","Bildirim geçmişi etkinleştirilsin mi?","Ativar histórico de notificações?","सूचना इतिहास चालू करें?","Aktifkan riwayat notifikasi?"),
      "Agree and enable" to listOf("Accepter et activer","Zustimmen und aktivieren","Aceptar y activar","Accetta e attiva","Kabul et ve etkinleştir","Aceitar e ativar","सहमत होकर चालू करें","Setuju dan aktifkan"),
      "Erase saved history?" to listOf("Effacer l’historique ?","Gespeicherten Verlauf löschen?","¿Borrar historial?","Eliminare la cronologia?","Kayıtlı geçmiş silinsin mi?","Apagar histórico guardado?","इतिहास मिटाएँ?","Hapus riwayat tersimpan?"),
      "Private media copies" to listOf("Copies privées de médias","Private Medienkopien","Copias multimedia privadas","Copie private dei media","Özel medya kopyaları","Cópias privadas de multimédia","निजी मीडिया प्रतियाँ","Salinan media pribadi"),
      "Storage: " to listOf("Stockage : ","Speicher: ","Almacenamiento: ","Spazio: ","Depolama: ","Armazenamento: ","संग्रहण: ","Penyimpanan: "),
      "Import" to listOf("Importer","Importieren","Importar","Importa","İçe aktar","Importar","आयात करें","Impor"),
      "Sort size" to listOf("Trier par taille","Nach Größe sortieren","Ordenar por tamaño","Ordina per dimensione","Boyuta göre sırala","Ordenar por tamanho","आकार अनुसार","Urutkan ukuran"),
      "File name or type" to listOf("Nom ou type de fichier","Dateiname oder Typ","Nombre o tipo de archivo","Nome o tipo di file","Dosya adı veya türü","Nome ou tipo de ficheiro","फ़ाइल नाम या प्रकार","Nama atau jenis file"),
      "Open" to listOf("Ouvrir","Öffnen","Abrir","Apri","Aç","Abrir","खोलें","Buka"),
      "Share" to listOf("Partager","Teilen","Compartir","Condividi","Paylaş","Partilhar","साझा करें","Bagikan"),
      "Delete" to listOf("Supprimer","Löschen","Eliminar","Elimina","Sil","Eliminar","हटाएँ","Hapus"),
      "Choose folder" to listOf("Choisir un dossier","Ordner auswählen","Elegir carpeta","Scegli cartella","Klasör seç","Escolher pasta","फ़ोल्डर चुनें","Pilih folder"),
      "Scan now" to listOf("Analyser maintenant","Jetzt scannen","Escanear ahora","Scansiona ora","Şimdi tara","Analisar agora","अभी स्कैन करें","Pindai sekarang"),
      "Auto-copy folder" to listOf("Copie automatique","Ordner automatisch kopieren","Copia automática","Copia automatica cartella","Otomatik klasör kopyalama","Cópia automática","फ़ोल्डर स्वतः कॉपी","Salin folder otomatis"),
      "Stop auto-copy" to listOf("Arrêter la copie","Automatische Kopie stoppen","Detener copia automática","Interrompi copia automatica","Otomatik kopyayı durdur","Parar cópia automática","स्वतः कॉपी रोकें","Hentikan salin otomatis"),
      "Ad privacy" to listOf("Confidentialité publicitaire","Werbedatenschutz","Privacidad de anuncios","Privacy annunci","Reklam gizliliği","Privacidade de anúncios","विज्ञापन गोपनीयता","Privasi iklan"),
      "Remove ads" to listOf("Supprimer les annonces","Werbung entfernen","Quitar anuncios","Rimuovi annunci","Reklamları kaldır","Remover anúncios","विज्ञापन हटाएँ","Hapus iklan"),
      "Restore purchases" to listOf("Restaurer les achats","Käufe wiederherstellen","Restaurar compras","Ripristina acquisti","Satın alımları geri yükle","Restaurar compras","खरीद पुनर्स्थापित करें","Pulihkan pembelian")
    )
    fun text(lang:String,en:String,ar:String):String {
        if(lang=="ar")return ar
        val i=codes.indexOf(lang)
        return if(i>=0) translations[en]?.getOrNull(i) ?: en else en
    }
}
