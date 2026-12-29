package com.emanuel5014.trainable.ui.screens.settings.search

/**
 * What people type for a setting besides its name, in any order. [en] starts with the English name and counts in every
 * language: many know the app, or the word, in English. A title need not be repeated in its own language.
 */
private class Words(
    val en: String, val it: String, val de: String, val es: String, val fr: String, val pt: String, val tr: String
)

/** The words of [key] for a phone in [language] (a two-letter code). */
fun searchWords(key: SettingKey, language: String): String = words(key).let {
    val own = when (language) {
        "it" -> it.it
        "de" -> it.de
        "es" -> it.es
        "fr" -> it.fr
        "pt" -> it.pt
        "tr" -> it.tr
        else -> ""
    }
    "${it.en} $own"
}

private fun words(key: SettingKey): Words = when (key) {
    SettingKey.ProfilePage -> Words(
        en = "Profile account me",
        it = "account atleta",
        de = "konto athlet",
        es = "cuenta atleta",
        fr = "compte athlète",
        pt = "conta atleta",
        tr = "hesap sporcu"
    )
    SettingKey.WorkoutPage -> Words(
        en = "Workout training session gym timer sets reps",
        it = "palestra sessione timer serie ripetizioni",
        de = "workout einheit fitnessstudio timer sätze wiederholungen",
        es = "gimnasio sesión temporizador series repeticiones",
        fr = "séance salle musculation minuteur séries répétitions",
        pt = "academia ginásio sessão temporizador séries repetições",
        tr = "idman spor salonu seans sayaç set tekrar"
    )
    SettingKey.ExercisesPage -> Words(
        en = "Exercises library movements create new custom list",
        it = "libreria movimenti crea nuovo elenco archivio",
        de = "bibliothek bewegungen erstellen neue liste",
        es = "biblioteca movimientos crear nuevo lista",
        fr = "bibliothèque mouvements créer nouveau liste",
        pt = "biblioteca movimentos criar novo lista",
        tr = "kütüphane hareketler oluştur yeni liste"
    )
    SettingKey.AiPage -> Words(
        en = "AI artificial intelligence gemini gemma scan model",
        it = "ai intelligenza artificiale scansione modello",
        de = "ai künstliche intelligenz scannen modell",
        es = "ai inteligencia artificial escanear modelo",
        fr = "ai intelligence artificielle scanner modèle",
        pt = "ai inteligência artificial digitalizar modelo",
        tr = "ai yz zeka tarama model"
    )
    SettingKey.AppearancePage -> Words(
        en = "Appearance theme look style design customize personalization",
        it = "tema grafica stile design personalizza personalizzazione",
        de = "aussehen thema design stil anpassen personalisierung",
        es = "aspecto tema diseño estilo personalizar personalización",
        fr = "aspect thème design style personnaliser personnalisation",
        pt = "aspeto tema design estilo personalizar personalização",
        tr = "tema tasarım stil kişiselleştir kişiselleştirme"
    )
    SettingKey.NotificationsPage -> Words(
        en = "Notifications alerts reminders",
        it = "avvisi promemoria",
        de = "benachrichtigungen hinweise erinnerungen",
        es = "avisos alertas recordatorios",
        fr = "alertes rappels",
        pt = "avisos alertas lembretes",
        tr = "uyarılar hatırlatıcılar"
    )

    SettingKey.WeightUnit -> Words(
        en = "Weight Unit kg lb lbs kilograms pounds units metric imperial measure",
        it = "peso chili chilogrammi kilogrammi libbre metrico imperiale",
        de = "gewicht kilo kilogramm pfund einheiten metrisch imperial",
        es = "kilos kilogramos libras unidades métrico imperial medida",
        fr = "kilos kilogrammes livres unités métrique impérial mesure",
        pt = "quilos quilogramas libras unidades métrico imperial medida",
        tr = "kilo kilogram libre pound birim metrik ölçü"
    )
    SettingKey.DistanceUnit -> Words(
        en = "Distance Unit km mi kilometers kilometres miles units metric imperial cardio running",
        it = "misura chilometri miglia metrico imperiale corsa",
        de = "distanz kilometer meilen einheiten metrisch imperial laufen",
        es = "kilómetros millas unidades métrico imperial medida correr",
        fr = "kilomètres miles unités métrique impérial mesure course",
        pt = "quilómetros quilômetros milhas unidades métrico imperial medida corrida",
        tr = "kilometre mil birim metrik ölçü koşu"
    )
    SettingKey.WeeklyGoal -> Words(
        en = "Weekly goal target week days per week frequency streak",
        it = "settimana giorni target frequenza quante volte",
        de = "wochenziel woche tage häufigkeit serie",
        es = "meta semana días frecuencia racha",
        fr = "but semaine jours fréquence série",
        pt = "objetivo semana dias frequência sequência",
        tr = "hafta gün sıklık seri"
    )
    SettingKey.WeekStart -> Words(
        en = "Week start first day monday sunday calendar",
        it = "primo giorno lunedì domenica calendario comincia",
        de = "erster tag montag sonntag kalender start",
        es = "primer día lunes domingo calendario empieza",
        fr = "premier jour lundi dimanche calendrier commence",
        pt = "primeiro dia segunda domingo calendário começa",
        tr = "ilk gün pazartesi pazar takvim başlangıç"
    )
    SettingKey.Haptics -> Words(
        en = "Tactile Feedback haptic haptics vibration vibrate touch",
        it = "vibrazione vibrazioni vibra tattile tocco",
        de = "vibration vibrieren tastsinn berührung",
        es = "vibración vibrar táctil toque",
        fr = "vibration vibrer tactile toucher",
        pt = "vibração vibrar háptico toque",
        tr = "titreşim titret dokunma"
    )
    // Whoever cannot read the app looks for it in their own words, whatever language it is in
    SettingKey.Language -> Words(
        en = "Language translation locale english inglese lingua italiano italian sprache deutsch german idioma español spanish castellano " +
            "langue français french português portuguese dil türkçe turkish",
        it = "traduzione tedesco spagnolo francese portoghese turco",
        de = "übersetzung englisch italienisch spanisch französisch portugiesisch türkisch",
        es = "traducción inglés alemán francés portugués turco",
        fr = "traduction anglais italien allemand espagnol portugais turc",
        pt = "tradução inglês alemão espanhol francês turco",
        tr = "çeviri ingilizce italyanca almanca ispanyolca fransızca portekizce"
    )
    SettingKey.SwipeActions -> Words(
        en = "Swipe Actions gesture gestures slide delete archive edit quick",
        it = "gesti gesto scorri scorrimento elimina archivia modifica trascina",
        de = "gesten geste wischen löschen archivieren bearbeiten",
        es = "gestos gesto deslizar eliminar archivar editar",
        fr = "gestes geste glisser balayer supprimer archiver modifier",
        pt = "gestos gesto deslizar eliminar excluir arquivar editar",
        tr = "hareket jest sil arşivle düzenle"
    )
    SettingKey.GuideTips -> Words(
        en = "Tips on the spot guide help hints tutorial",
        it = "guida aiuto consigli tutorial",
        de = "anleitung hilfe hinweise tutorial",
        es = "guía ayuda sugerencias tutorial",
        fr = "guide aide conseils tutoriel",
        pt = "guia ajuda sugestões tutorial",
        tr = "rehber yardım öneri eğitim"
    )
    SettingKey.GuideFirstSteps -> Words(
        en = "First steps guide help getting started checklist tutorial",
        it = "guida aiuto iniziare lista tutorial",
        de = "anleitung hilfe einstieg checkliste tutorial",
        es = "guía ayuda empezar lista tutorial",
        fr = "guide aide débuter liste tutoriel",
        pt = "guia ajuda começar lista tutorial",
        tr = "rehber yardım başlangıç liste eğitim"
    )
    SettingKey.GuideRestart -> Words(
        en = "Start over guide help tutorial again restart",
        it = "guida aiuto tutorial rivedi riavvia",
        de = "anleitung hilfe tutorial erneut neustart",
        es = "guía ayuda tutorial otra vez reiniciar",
        fr = "guide aide tutoriel revoir relancer",
        pt = "guia ajuda tutorial rever reiniciar",
        tr = "rehber yardım eğitim tekrar yeniden"
    )
    SettingKey.AutoBackup -> Words(
        en = "Auto Backup automatic save copy data cloud schedule",
        it = "salva salvataggio copia sicurezza dati programmato cloud",
        de = "sicherung sichern speichern kopie daten cloud",
        es = "automática guardar respaldo datos nube backup cloud",
        fr = "sauvegarder enregistrer copie données cloud",
        pt = "guardar salvar cópia segurança dados nuvem cloud",
        tr = "yedek kaydet kopya veri bulut"
    )
    SettingKey.BackupFolder -> Words(
        en = "Storage Location backup folder path directory save files",
        it = "cartella percorso salva file archivio",
        de = "ordner pfad verzeichnis speichern dateien sicherung",
        es = "almacenamiento carpeta ruta guardar archivos copia",
        fr = "stockage dossier chemin enregistrer fichiers sauvegarde",
        pt = "pasta caminho guardar salvar ficheiros arquivos",
        tr = "klasör yol kaydet dosyalar yedek"
    )
    SettingKey.Nextcloud -> Words(
        en = "Nextcloud Cloud Backup server save sync online data",
        it = "salva salvataggio copia sicurezza sincronizza dati",
        de = "sicherung sichern speichern synchronisieren daten",
        es = "guardar respaldo nube servidor sincronizar datos",
        fr = "sauvegarder enregistrer nuage serveur synchroniser données",
        pt = "guardar salvar cópia servidor sincronizar dados",
        tr = "yedek kaydet sunucu eşitle senkronize veri"
    )
    SettingKey.NextcloudAuto -> Words(
        en = "Nextcloud Auto-Backup automatic cloud sync schedule wifi upload",
        it = "automatico salva sincronizza carica programmato",
        de = "automatisch sicherung synchronisieren hochladen wlan",
        es = "automática copia sincronizar subir nube",
        fr = "automatique sauvegarde synchroniser envoyer wifi",
        pt = "automático cópia sincronizar enviar nuvem",
        tr = "otomatik yedek eşitle yükle bulut"
    )
    SettingKey.NextcloudFolder -> Words(
        en = "Remote Folder nextcloud cloud path directory",
        it = "percorso server cloud",
        de = "ordner pfad entfernt cloud",
        es = "ruta nube servidor",
        fr = "chemin distant nuage serveur",
        pt = "caminho nuvem servidor",
        tr = "yol uzak bulut sunucu"
    )
    SettingKey.NextcloudNow -> Words(
        en = "Backup to Nextcloud now cloud save upload",
        it = "adesso ora salva carica copia",
        de = "jetzt sichern sicherung hochladen",
        es = "ahora guardar subir copia nube",
        fr = "maintenant sauvegarder envoyer nuage",
        pt = "agora guardar salvar enviar cópia nuvem",
        tr = "şimdi yedekle yükle bulut"
    )
    SettingKey.NextcloudRestore -> Words(
        en = "Restore from Nextcloud backup cloud download recover",
        it = "recupera scarica backup",
        de = "sicherung herunterladen zurückholen",
        es = "recuperar descargar copia nube",
        fr = "récupérer télécharger sauvegarde nuage",
        pt = "recuperar transferir baixar cópia nuvem",
        tr = "kurtar indir yedek bulut"
    )
    SettingKey.ExportDatabase -> Words(
        en = "Export database backup save data file share zip transfer",
        it = "backup salva dati file copia trasferisci",
        de = "sicherung sichern speichern daten datei übertragen",
        es = "copia guardar datos archivo transferir backup",
        fr = "sauvegarde enregistrer fichier transférer copie",
        pt = "cópia guardar salvar ficheiro arquivo transferir backup",
        tr = "yedek kaydet veri dosya aktar"
    )
    SettingKey.ImportDatabase -> Words(
        en = "Import database restore backup data file zip load transfer",
        it = "ripristina backup dati file carica recupera",
        de = "wiederherstellen sicherung daten datei laden",
        es = "restaurar copia datos archivo cargar backup",
        fr = "restaurer sauvegarde fichier charger",
        pt = "restaurar cópia ficheiro arquivo carregar backup",
        tr = "geri yükle yedek veri dosya"
    )
    SettingKey.ExportCsv -> Words(
        en = "Export CSV excel spreadsheet table history data workouts",
        it = "excel foglio calcolo tabella storico cronologia dati allenamenti",
        de = "excel tabelle verlauf daten trainings",
        es = "excel hoja cálculo tabla historial datos entrenamientos",
        fr = "excel tableur tableau historique données entraînements",
        pt = "excel folha planilha tabela histórico dados treinos",
        tr = "excel tablo geçmiş veri antrenmanlar"
    )
    SettingKey.ImportCsv -> Words(
        en = "Import CSV excel spreadsheet table history data strong hevy other apps",
        it = "excel foglio calcolo tabella storico cronologia dati altre app",
        de = "excel tabelle verlauf daten andere apps",
        es = "excel hoja cálculo tabla historial datos otras apps",
        fr = "excel tableur tableau historique données autres applis",
        pt = "excel folha planilha tabela histórico dados outras apps",
        tr = "excel tablo geçmiş veri diğer uygulamalar"
    )
    SettingKey.ResetApp -> Words(
        en = "Reset app delete erase all data clear wipe start over",
        it = "cancella elimina tutto dati azzera ripristina reimposta",
        de = "löschen alle daten leeren neu anfangen",
        es = "borrar eliminar todo datos restablecer",
        fr = "effacer supprimer tout données remettre zéro",
        pt = "apagar eliminar tudo dados repor zerar",
        tr = "sil temizle tüm veri baştan"
    )
    SettingKey.WebDashboard -> Words(
        en = "Web Dashboard server browser computer pc wifi local network",
        it = "browser computer rete wifi server locale",
        de = "browser rechner netzwerk wlan server",
        es = "navegador ordenador computadora red wifi servidor",
        fr = "navigateur ordinateur réseau wifi serveur",
        pt = "navegador computador rede wifi servidor",
        tr = "tarayıcı bilgisayar ağ sunucu"
    )
    SettingKey.CheckUpdates -> Words(
        en = "Check for Updates new version upgrade download",
        it = "aggiorna aggiornamento nuova versione scarica",
        de = "aktualisieren aktualisierung neue version",
        es = "actualizar actualización nueva versión descargar",
        fr = "mettre jour mise nouvelle version télécharger",
        pt = "atualizar atualização nova versão transferir",
        tr = "güncelle güncelleme yeni sürüm indir"
    )
    SettingKey.BetaUpdates -> Words(
        en = "Beta updates preview prerelease test early version",
        it = "anteprima prova versione aggiorna",
        de = "vorschau testversion vorab aktualisieren",
        es = "vista previa prueba versión actualizar",
        fr = "aperçu essai version avance",
        pt = "antevisão teste versão atualizar",
        tr = "önizleme deneme sürüm güncelle"
    )
    SettingKey.WhatsNew -> Words(
        en = "What's new in this version changelog release notes changes updates",
        it = "novità modifiche note rilascio aggiornamento cambiamenti",
        de = "neuigkeiten änderungen versionshinweise",
        es = "novedades cambios notas actualización",
        fr = "nouveautés changements notes mise jour",
        pt = "novidades alterações mudanças notas atualização",
        tr = "yenilikler değişiklikler notlar sürüm"
    )
    SettingKey.GitHub -> Words(
        en = "Star on GitHub source code open repository issue bug feedback",
        it = "stella codice sorgente segnala problema errore",
        de = "stern quellcode fehler melden",
        es = "estrella código fuente informar error",
        fr = "étoile code source signaler erreur",
        pt = "estrela código fonte reportar erro",
        tr = "yıldız kaynak kod hata bildir"
    )
    SettingKey.Coffee -> Words(
        en = "Buy me a coffee donate donation support kofi tip",
        it = "dona donazione supporta sostieni",
        de = "kaffee spenden spende unterstützen",
        es = "café donar donación apoyar",
        fr = "café don donner soutenir",
        pt = "café doar doação apoiar",
        tr = "kahve bağış destek"
    )
    SettingKey.Donors -> Words(
        en = "Supporters & Donors donations thanks credits",
        it = "donazioni ringraziamenti grazie supporto",
        de = "spenden danke dank",
        es = "donaciones gracias agradecimientos",
        fr = "dons merci remerciements soutiens",
        pt = "doações obrigado agradecimentos",
        tr = "bağış teşekkür"
    )

    SettingKey.ProfilePhoto -> Words(
        en = "Profile photo avatar picture image initials",
        it = "avatar immagine iniziali ritratto",
        de = "avatar foto bild initialen",
        es = "avatar imagen iniciales",
        fr = "avatar image initiales",
        pt = "avatar imagem iniciais fotografia",
        tr = "avatar resim baş harfler"
    )
    SettingKey.Nickname -> Words(
        en = "Nickname name username",
        it = "nome utente soprannome",
        de = "name benutzername spitzname",
        es = "nombre usuario",
        fr = "nom utilisateur surnom",
        pt = "nome utilizador usuário",
        tr = "ad isim kullanıcı takma"
    )
    SettingKey.CardBackground -> Words(
        en = "Card background membership gym pass decoration photo",
        it = "tessera palestra abbonamento decorazione foto",
        de = "mitgliedskarte ausweis dekoration foto",
        es = "carnet gimnasio decoración foto",
        fr = "abonnement salle décoration photo",
        pt = "cartão academia ginásio decoração foto",
        tr = "üyelik salon süsleme fotoğraf"
    )
    SettingKey.ProfileReset -> Words(
        en = "Reset profile default clear",
        it = "azzera reimposta predefinito",
        de = "zurücksetzen standard",
        es = "restablecer predeterminado",
        fr = "réinitialiser défaut",
        pt = "repor redefinir predefinido",
        tr = "sıfırla varsayılan"
    )

    SettingKey.WorkoutTimer -> Words(
        en = "Workout Timer clock duration elapsed stopwatch total time",
        it = "cronometro durata tempo totale orologio",
        de = "uhr dauer stoppuhr gesamtzeit zeit",
        es = "cronómetro duración tiempo total reloj",
        fr = "chronomètre durée temps total horloge",
        pt = "cronómetro cronômetro duração tempo total relógio",
        tr = "kronometre süre toplam zaman saat"
    )
    SettingKey.MusicControls -> Words(
        en = "Music controls player song spotify playback media",
        it = "canzone canzoni brano riproduzione lettore",
        de = "lied lieder wiedergabe player",
        es = "canción canciones reproductor reproducción",
        fr = "chanson chansons lecteur lecture",
        pt = "canção canções leitor reprodução",
        tr = "şarkı çalar oynatma"
    )
    SettingKey.Spotify -> Words(
        en = "Spotify client id code developer music player",
        it = "codice sviluppatore musica lettore",
        de = "code entwickler musik player",
        es = "código desarrollador música reproductor",
        fr = "code développeur musique lecteur",
        pt = "código programador desenvolvedor música leitor",
        tr = "kod geliştirici müzik çalar"
    )
    SettingKey.InlineChanges -> Words(
        en = "Inline Modifications edit add sets exercises reorder change routine during",
        it = "modifica aggiungi serie esercizi riordina cambia scheda durante",
        de = "bearbeiten hinzufügen sätze übungen sortieren ändern",
        es = "editar añadir series ejercicios reordenar cambiar rutina",
        fr = "modifier ajouter séries exercices réorganiser changer programme",
        pt = "editar adicionar séries exercícios reordenar mudar plano",
        tr = "düzenle ekle set egzersiz sırala değiştir"
    )
    SettingKey.MachineSetup -> Words(
        en = "Machine setup seat backrest pins height position adjustment",
        it = "sedile schienale perni altezza posizione macchinario",
        de = "sitz lehne stifte höhe position maschine",
        es = "asiento respaldo pines altura posición aparato",
        fr = "siège dossier goupilles hauteur position appareil",
        pt = "assento encosto pinos altura posição aparelho",
        tr = "koltuk sırtlık pim yükseklik konum"
    )
    SettingKey.SetDetails -> Words(
        en = "Set details rest-pause mini sets assisted partial reps technique dropset failure",
        it = "rest pause miniserie aiutate parziali tecnica cedimento",
        de = "rest pause teilwiederholungen unterstützt technik versagen",
        es = "rest pause parciales asistidas técnica fallo",
        fr = "rest pause partielles assistées technique échec",
        pt = "rest pause parciais assistidas técnica falha",
        tr = "kısmi yardımlı teknik tükeniş"
    )
    SettingKey.Rpe -> Words(
        en = "Perceived effort (RPE) RIR rate scale intensity exertion hard borg reserve",
        it = "sforzo fatica scala intensità riserva cedimento",
        de = "belastung skala intensität reserve",
        es = "escala intensidad reserva fatiga",
        fr = "échelle intensité réserve fatigue",
        pt = "escala intensidade reserva fadiga",
        tr = "zorluk ölçek yoğunluk yedek"
    )
    SettingKey.PlateCalculator -> Words(
        en = "Plate calculator plates bar barbell load discs per side",
        it = "bilanciere carico pesi lato calcola",
        de = "hantel stange gewicht beladen seite rechnen",
        es = "barra carga pesas lado calcular",
        fr = "barre charge poids côté calculer calculatrice",
        pt = "barra carga pesos discos lado calcular",
        tr = "bar halter yük ağırlık disk hesapla"
    )
    SettingKey.GymPlates -> Words(
        en = "Available plates gym discs weights calculator",
        it = "palestra pesi ghisa calcolatore",
        de = "gewichte studio rechner",
        es = "pesas gimnasio calculadora",
        fr = "poids salle calculateur",
        pt = "pesos discos academia ginásio calculadora",
        tr = "ağırlık disk salon"
    )
    SettingKey.RestTimer -> Words(
        en = "Rest timer pause break countdown between sets recovery",
        it = "pausa riposo conto alla rovescia tra serie",
        de = "pause erholung ruhe countdown zwischen sätze",
        es = "pausa recuperación cuenta atrás entre series",
        fr = "pause récupération compte rebours entre séries",
        pt = "pausa recuperação intervalo contagem entre séries",
        tr = "mola ara geri sayım set arası"
    )
    SettingKey.TimerButtons -> Words(
        en = "Timer buttons plus minus seconds rest warmup add remove",
        it = "tasti bottoni più meno secondi recupero",
        de = "plus minus sekunden pause knöpfe",
        es = "más menos segundos descanso",
        fr = "plus moins secondes repos",
        pt = "mais menos segundos descanso",
        tr = "artı eksi saniye dinlenme buton"
    )
    SettingKey.TimerAdd -> Words(
        en = "Add time plus seconds timer button rest",
        it = "più secondi timer recupero tasto",
        de = "plus sekunden timer pause",
        es = "más segundos temporizador descanso",
        fr = "plus secondes minuteur repos",
        pt = "mais segundos temporizador descanso",
        tr = "artı saniye sayaç dinlenme"
    )
    SettingKey.TimerSubtract -> Words(
        en = "Remove time minus subtract seconds timer button rest",
        it = "meno secondi timer recupero tasto",
        de = "minus sekunden timer pause",
        es = "menos segundos temporizador descanso",
        fr = "moins secondes minuteur repos",
        pt = "menos segundos temporizador descanso",
        tr = "eksi saniye sayaç dinlenme"
    )
    SettingKey.SetDoneButton -> Words(
        en = "Set done button next log complete notification rest",
        it = "completa segna prossima notifica recupero tasto",
        de = "nächster abschließen benachrichtigung pause",
        es = "siguiente completar notificación descanso",
        fr = "suivante terminer notification repos",
        pt = "próxima concluir notificação descanso",
        tr = "sonraki tamamla bildirim dinlenme"
    )
    SettingKey.CardioAutoStop -> Words(
        en = "Auto-stop cardio at target timer automatic time goal treadmill running",
        it = "ferma pausa obiettivo tempo tapis roulant corsa",
        de = "automatisch anhalten zeit laufband laufen",
        es = "parar detener tiempo cinta correr",
        fr = "automatique arrêter temps tapis course",
        pt = "parar tempo passadeira esteira corrida",
        tr = "durdur süre koşu bandı"
    )
    SettingKey.CardioScreenOn -> Words(
        en = "Keep screen on during cardio awake display sleep always",
        it = "display attivo spegni spegnimento standby",
        de = "display wach ausschalten",
        es = "despierta apagar siempre",
        fr = "éveillé éteindre veille",
        pt = "ecrã ativo apagar",
        tr = "uyanık kapanma"
    )
    SettingKey.TimedAutoStop -> Words(
        en = "Auto-stop timed sets at target timer automatic time plank hold isometric",
        it = "ferma pausa obiettivo plank tenuta isometria isometrico",
        de = "automatisch anhalten planke halten isometrisch",
        es = "parar detener tiempo plancha isométrico",
        fr = "automatique arrêter temps planche gainage isométrique",
        pt = "parar tempo prancha isométrico",
        tr = "durdur plank izometrik"
    )
    SettingKey.TimedAutoAdvance -> Words(
        en = "Auto-advance timed sets automatic next circuit continue hands free",
        it = "automatico prossima circuito continua",
        de = "automatisch nächster zirkel weiter",
        es = "automático siguiente circuito continuar",
        fr = "automatique suivante circuit continuer",
        pt = "automático próxima circuito continuar",
        tr = "sonraki devre devam"
    )
    SettingKey.TimedScreenOn -> Words(
        en = "Keep screen on during timed sets awake display sleep always",
        it = "display attivo spegni spegnimento standby",
        de = "display wach ausschalten",
        es = "despierta apagar siempre",
        fr = "éveillé éteindre veille",
        pt = "ecrã ativo apagar",
        tr = "uyanık kapanma"
    )
    SettingKey.StartingWeight -> Words(
        en = "Starting weight initial load routine preset default",
        it = "iniziale carico scheda predefinito",
        de = "anfangsgewicht last plan vorgabe",
        es = "carga partida rutina predeterminado",
        fr = "initial charge programme défaut",
        pt = "carga partida plano predefinido",
        tr = "ilk yük program varsayılan"
    )
    SettingKey.StartingReps -> Words(
        en = "Starting reps repetitions initial last workout routine",
        it = "reps iniziali ultimo allenamento scheda",
        de = "reps anfang letztes training plan",
        es = "reps último entrenamiento rutina",
        fr = "reps initiales dernier entraînement programme",
        pt = "reps último treino plano",
        tr = "ilk son antrenman program"
    )
    SettingKey.CompareReps -> Words(
        en = "Compare reps repetitions both routine last workout colour color beside",
        it = "confronta reps entrambe scheda ultima volta colore accanto",
        de = "vergleichen reps beide plan letztes mal farbe daneben",
        es = "comparar reps ambas rutina última vez color junto",
        fr = "comparer reps deux programme dernière fois couleur côté",
        pt = "comparar reps ambas plano última vez cor lado",
        tr = "karşılaştır iki program son sefer renk yanında"
    )
    SettingKey.HeavierSuggestion -> Words(
        en = "Suggest a heavier weight progression double progressive overload increase",
        it = "progressione sovraccarico aumenta carico consiglia",
        de = "progression steigern steigerung schwerer",
        es = "progresión sobrecarga aumentar carga",
        fr = "progression surcharge augmenter poids",
        pt = "progressão sobrecarga aumentar carga",
        tr = "ilerleme artır yük"
    )
    SettingKey.AdvancedProgramming -> Words(
        en = "Advanced programming percentage 1rm powerlifting weeks techniques chains pauses program",
        it = "percentuale massimale powerlifting settimane tecniche catene fermi programma",
        de = "prozent powerlifting wochen techniken ketten programm",
        es = "porcentaje powerlifting semanas técnicas cadenas programa",
        fr = "pourcentage powerlifting semaines techniques chaînes programme",
        pt = "percentagem powerlifting semanas técnicas correntes programa",
        tr = "yüzde powerlifting hafta teknik zincir program"
    )
    SettingKey.OneRepMaxes -> Words(
        en = "1RMs one rep max maximum strength percentage",
        it = "massimale 1rm forza massimo percentuale",
        de = "maximalkraft maximum kraft prozent",
        es = "máximo máximos fuerza porcentaje repetición",
        fr = "maximum maximums force pourcentage répétition",
        pt = "máximo máximos força percentagem repetição",
        tr = "maksimum tekrar kuvvet yüzde"
    )
    SettingKey.LoadRounding -> Words(
        en = "Load rounding round increment plates percentage step",
        it = "arrotonda carico incremento dischi peso",
        de = "runden gewicht schritt scheiben",
        es = "redondear peso incremento discos",
        fr = "arrondir poids incrément disques",
        pt = "arredondar peso incremento anilhas",
        tr = "yuvarla ağırlık artış plaka"
    )
    SettingKey.DeloadWeight -> Words(
        en = "Proposed weight deload percentage lighter recovery",
        it = "scarico percentuale leggero settimana",
        de = "deload entlastung prozent leichter",
        es = "descarga deload porcentaje ligero",
        fr = "décharge deload pourcentage léger poids",
        pt = "descarga deload percentagem leve",
        tr = "deload hafifletme yüzde"
    )
    SettingKey.DeloadGoal -> Words(
        en = "Counts for the weekly goal deload",
        it = "scarico settimana giorni",
        de = "deload entlastung woche tage",
        es = "descarga deload meta semana",
        fr = "décharge deload but semaine",
        pt = "descarga deload meta semana",
        tr = "deload hafifletme hafta"
    )
    SettingKey.Journal -> Words(
        en = "Workout journal diary notes tags rating log",
        it = "note appunti tag voto",
        de = "notizen tags bewertung",
        es = "notas etiquetas valoración bitácora",
        fr = "carnet notes tags évaluation",
        pt = "notas tags avaliação registo",
        tr = "notlar etiketler puan defter"
    )
    SettingKey.JournalAtFinish -> Words(
        en = "Ask when finishing journal diary end workout prompt",
        it = "fine diario domanda finisci",
        de = "tagebuch ende training",
        es = "diario final entrenamiento preguntar",
        fr = "journal fin entraînement demander",
        pt = "diário fim treino perguntar",
        tr = "günlük bitiş antrenman sor"
    )
    SettingKey.JournalRating -> Words(
        en = "Star rating stars journal score mood",
        it = "valutazione stella diario punteggio",
        de = "sterne tagebuch bewerten",
        es = "estrella puntuación diario",
        fr = "étoile note journal",
        pt = "estrela pontuação diário",
        tr = "yıldızlar değerlendirme günlük"
    )
    SettingKey.JournalTags -> Words(
        en = "Manage tags labels journal rename color",
        it = "etichette diario rinomina colore",
        de = "etiketten tagebuch umbenennen farbe",
        es = "tags diario renombrar color",
        fr = "étiquettes journal renommer couleur",
        pt = "etiquetas diário renomear cor",
        tr = "tag günlük yeniden adlandır renk"
    )
    SettingKey.HeartRate -> Words(
        en = "Heart rate from Health Connect bpm pulse calories watch band garmin samsung fitbit zepp",
        it = "cardiaco frequenza cuore pulsazioni calorie orologio salute",
        de = "puls herz kalorien uhr gesundheit",
        es = "pulso corazón latidos calorías reloj salud",
        fr = "pouls coeur battements calories montre santé",
        pt = "pulso coração batimentos calorias relógio saúde",
        tr = "kalp atış kalori saat sağlık"
    )
    SettingKey.MaxHeartRate -> Words(
        en = "Maximum heart rate max bpm pulse zones age",
        it = "battito massimo cuore zone età",
        de = "maximale herzfrequenz puls herz zonen alter",
        es = "pulso corazón zonas edad",
        fr = "pouls coeur zones âge",
        pt = "pulso coração zonas idade",
        tr = "kalp atış bölge yaş"
    )

    SettingKey.ExerciseMedia -> Words(
        en = "Show in Workouts exercise media image images photo gif video picture",
        it = "immagini immagine foto gif video esercizio media",
        de = "bilder bild foto gif video übung medien",
        es = "imágenes imagen foto gif vídeo ejercicio",
        fr = "images image photo gif vidéo exercice",
        pt = "imagens imagem foto gif vídeo exercício",
        tr = "resim görsel fotoğraf gif video egzersiz"
    )
    SettingKey.LargePreview -> Words(
        en = "Large Preview big image exercise media gif",
        it = "immagine foto gif esercizio ingrandita",
        de = "bild foto gif übung",
        es = "imagen foto gif ejercicio",
        fr = "image photo gif exercice",
        pt = "imagem foto gif exercício antevisão",
        tr = "resim görsel gif egzersiz"
    )
    SettingKey.EditablePresets -> Words(
        en = "Editable Preset Exercises rename default edit names",
        it = "rinomina predefiniti modifica nomi",
        de = "umbenennen standard bearbeiten namen",
        es = "renombrar predeterminados editar nombres",
        fr = "renommer défaut modifier noms",
        pt = "renomear editar nomes",
        tr = "yeniden adlandır varsayılan isim"
    )
    SettingKey.ResetExerciseNames -> Words(
        en = "Reset Exercise Names restore default original",
        it = "ripristina originali predefiniti",
        de = "zurücksetzen original namen",
        es = "restaurar originales nombres",
        fr = "restaurer originaux noms",
        pt = "restaurar originais nomes",
        tr = "sıfırla özgün isim"
    )
    SettingKey.CustomCategories -> Words(
        en = "Custom Categories muscle group groups exercises",
        it = "gruppi muscolari gruppo muscoli esercizi",
        de = "eigene muskelgruppen muskeln übungen",
        es = "grupos musculares músculos ejercicios",
        fr = "groupes musculaires muscles exercices",
        pt = "grupos musculares músculos exercícios",
        tr = "kas grupları kaslar egzersiz"
    )

    SettingKey.AiScan -> Words(
        en = "AI sheet scan photo camera routine paper import ocr artificial intelligence",
        it = "foto fotocamera carta importa intelligenza artificiale scansiona",
        de = "foto kamera papier importieren künstliche intelligenz scannen",
        es = "foto cámara papel importar inteligencia artificial escanear",
        fr = "photo caméra papier importer intelligence artificielle scanner",
        pt = "foto câmara papel importar inteligência artificial digitalizar",
        tr = "fotoğraf kamera içe aktar program"
    )
    SettingKey.AiProviders -> Words(
        en = "Where the AI runs provider add api key gemini openai cloud pc server ollama on this phone",
        it = "provider fornitore aggiungi chiave cloud telefono",
        de = "anbieter hinzufügen schlüssel cloud telefon",
        es = "proveedor añadir clave nube teléfono",
        fr = "fournisseur ajouter clé nuage téléphone",
        pt = "fornecedor provedor adicionar chave nuvem telemóvel",
        tr = "sağlayıcı ekle anahtar bulut telefon"
    )
    SettingKey.AiModel -> Words(
        en = "Model gemma download delete import offline local ai",
        it = "scarica elimina importa telefono ia",
        de = "herunterladen löschen importieren telefon ki",
        es = "descargar eliminar importar teléfono ia",
        fr = "télécharger supprimer importer téléphone ia",
        pt = "transferir baixar eliminar importar telemóvel ia",
        tr = "indir sil içe aktar telefon"
    )
    SettingKey.AiAnalytics -> Words(
        en = "Device resource analytics ram cpu battery temperature speed performance ai",
        it = "batteria temperatura velocità prestazioni ia",
        de = "akku temperatur geschwindigkeit leistung ki",
        es = "batería temperatura velocidad rendimiento ia",
        fr = "batterie température vitesse performances ia",
        pt = "bateria temperatura velocidade desempenho ia",
        tr = "pil sıcaklık hız performans"
    )

    SettingKey.OriginalLook -> Words(
        en = "The original look restore defaults reset appearance theme",
        it = "ripristina predefiniti reimposta tema grafica",
        de = "zurücksetzen standard aussehen thema",
        es = "restaurar predeterminados restablecer tema",
        fr = "restaurer défaut réinitialiser thème aspect",
        pt = "repor predefinições restaurar aspeto tema",
        tr = "sıfırla varsayılan tema"
    )
    SettingKey.Style -> Words(
        en = "Style ritmo material 3 you theme design look",
        it = "tema grafica design aspetto",
        de = "thema design aussehen",
        es = "tema diseño aspecto",
        fr = "thème design aspect",
        pt = "tema design visual aspeto",
        tr = "tema tasarım görünüm"
    )
    SettingKey.Color -> Words(
        en = "Color colour colors theme accent palette monochrome custom photo wallpaper dynamic",
        it = "colori tema accento tavolozza palette monocromatico personalizzato foto",
        de = "farben thema akzent palette einfarbig eigene foto hintergrundbild",
        es = "colores tema acento paleta monocromo personalizado foto",
        fr = "couleurs thème accent palette monochrome personnalisée photo",
        pt = "cores tema destaque paleta monocromático personalizada foto",
        tr = "renkler tema vurgu palet tek özel fotoğraf"
    )
    SettingKey.Scheme -> Words(
        en = "Scheme color material vibrant tonal expressive theme",
        it = "colori colore tema vivace tonale",
        de = "farben farbschema thema lebendig",
        es = "colores color tema vibrante",
        fr = "couleurs couleur thème vif",
        pt = "cores cor tema vibrante",
        tr = "renk renkler tema canlı"
    )
    SettingKey.Contrast -> Words(
        en = "Contrast readability accessibility high visibility",
        it = "leggibilità accessibilità alto visibilità",
        de = "lesbarkeit barrierefreiheit hoch",
        es = "legibilidad accesibilidad alto",
        fr = "lisibilité accessibilité élevé",
        pt = "legibilidade acessibilidade alto",
        tr = "okunabilirlik erişilebilirlik yüksek"
    )
    SettingKey.AdvancedColors -> Words(
        en = "Advanced secondary tertiary accent background tint colors",
        it = "secondario terziario accento tinta sfondo colori",
        de = "sekundär tertiär akzent hintergrund tönung farben",
        es = "secundario terciario acento tinte fondo colores",
        fr = "secondaire tertiaire accent teinte fond couleurs",
        pt = "secundário terciário destaque tom fundo cores",
        tr = "ikincil üçüncül vurgu ton arka plan renkler"
    )
    SettingKey.SavedThemes -> Words(
        en = "Saved themes save theme my colors",
        it = "tema salva colori miei",
        de = "thema speichern farben",
        es = "tema guardar colores",
        fr = "thème enregistrer couleurs",
        pt = "tema guardar salvar cores",
        tr = "tema kaydet renkler"
    )
    SettingKey.Mode -> Words(
        en = "Mode dark light night day system automatic theme",
        it = "scuro scura chiaro chiara notte notturna giorno sistema automatico tema buio",
        de = "dunkel dunkelmodus hell nacht tag system automatisch thema",
        es = "oscuro claro noche día sistema automático tema",
        fr = "sombre clair nuit jour système automatique thème",
        pt = "escuro claro noite dia sistema automático tema",
        tr = "koyu karanlık açık gece gündüz sistem otomatik tema"
    )
    SettingKey.PureBlack -> Words(
        en = "Pure black dark amoled oled battery theme",
        it = "scuro notte amoled oled batteria tema",
        de = "dunkel nacht amoled oled akku thema",
        es = "oscuro noche amoled oled batería tema",
        fr = "sombre nuit amoled oled batterie thème",
        pt = "escuro noite amoled oled bateria tema",
        tr = "koyu gece amoled oled pil tema"
    )
    SettingKey.Background -> Words(
        en = "Background wallpaper photo logo image picture none",
        it = "foto logo immagine schermata nessuno",
        de = "hintergrundbild foto logo bild",
        es = "foto logotipo imagen pantalla",
        fr = "fond photo logo image écran",
        pt = "foto logótipo imagem ecrã tela",
        tr = "fotoğraf logo resim duvar kağıdı"
    )
    SettingKey.BackgroundIntensity -> Words(
        en = "Intensity background strength opacity transparency",
        it = "sfondo opacità trasparenza forza",
        de = "hintergrund stärke deckkraft transparenz",
        es = "fondo fuerza opacidad transparencia",
        fr = "fond force opacité transparence",
        pt = "fundo força opacidade transparência",
        tr = "arka plan güç opaklık saydamlık"
    )
    SettingKey.BackgroundBlur -> Words(
        en = "Blur background blurred soft",
        it = "sfondo sfoca sfocato",
        de = "hintergrund unschärfe weichzeichnen",
        es = "fondo desenfoque borroso",
        fr = "fond flou floute",
        pt = "fundo desfocar desfoque",
        tr = "arka plan bulanık bulanıklık"
    )
    SettingKey.WorkoutGlow -> Words(
        en = "Glow behind the workout background animated colors light",
        it = "luce animato sfondo colori alone",
        de = "licht animiert hintergrund farben",
        es = "luz animado fondo colores brillo",
        fr = "lumière animé fond couleurs halo",
        pt = "luz animado fundo cores",
        tr = "ışık hareketli arka plan renkler"
    )
    SettingKey.GlowIntensity -> Words(
        en = "Intensity glow workout strength",
        it = "bagliore allenamento forza luce",
        de = "leuchten training stärke",
        es = "resplandor entrenamiento fuerza brillo",
        fr = "lueur séance force halo",
        pt = "brilho treino força",
        tr = "parıltı antrenman güç"
    )
    SettingKey.NavBar -> Words(
        en = "Navigation bar floating expressive classic tab bottom menu style",
        it = "menu fluttuante classica basso schede stile",
        de = "menü schwebend klassisch unten tabs",
        es = "menú flotante clásica inferior pestañas",
        fr = "menu flottante classique bas onglets",
        pt = "menu flutuante clássica inferior separadores",
        tr = "menü yüzen klasik alt sekmeler"
    )
    SettingKey.FrostedPanels -> Words(
        en = "Frosted panels frost blur sheets menus windows blurred",
        it = "sfocatura satinato smerigliato finestre menu",
        de = "milchglas unschärfe menüs panels",
        es = "desenfoque esmerilado ventanas menús",
        fr = "flou givré fenêtres menus dépoli",
        pt = "desfoque fosco janelas menus",
        tr = "bulanık pencere menü buz"
    )
    SettingKey.LiquidGlass -> Words(
        en = "Liquid Glass ios transparent transparency effect",
        it = "vetro liquido trasparente trasparenza effetto",
        de = "glas flüssig transparent transparenz effekt",
        es = "cristal vidrio líquido transparente efecto",
        fr = "verre liquide transparent transparence effet",
        pt = "vidro líquido transparente efeito",
        tr = "cam sıvı saydam şeffaf efekt"
    )
    SettingKey.GlassIntensity -> Words(
        en = "Glass intensity transparency opacity clear",
        it = "trasparenza opacità trasparente",
        de = "transparenz deckkraft stärke",
        es = "transparencia opacidad fuerza",
        fr = "transparence opacité force",
        pt = "transparência opacidade força",
        tr = "saydamlık opaklık güç"
    )
    SettingKey.GlassBlur -> Words(
        en = "Glass blur frosted blurred",
        it = "sfoca sfocato smerigliato",
        de = "unschärfe milchglas",
        es = "desenfoque esmerilado",
        fr = "flou dépoli",
        pt = "desfoque fosco",
        tr = "bulanık buzlu"
    )
    SettingKey.GlassStretch -> Words(
        en = "Stretch on touch glass elastic press deform animation",
        it = "elastico tocca premi animazione",
        de = "elastisch drücken animation",
        es = "elástico pulsar animación",
        fr = "élastique appuyer animation",
        pt = "elástico premir animação",
        tr = "esnek bas animasyon"
    )
    SettingKey.GlassCards -> Words(
        en = "Cards glass frosted",
        it = "schede riquadri",
        de = "karten glas",
        es = "tarjetas",
        fr = "cartes",
        pt = "cartões",
        tr = "kartlar"
    )
    SettingKey.GlassHeaderButtons -> Words(
        en = "Header buttons top bar back glass",
        it = "tasti alto indietro filtri",
        de = "kopfzeile oben zurück knöpfe",
        es = "cabecera arriba atrás",
        fr = "haut retour",
        pt = "topo voltar",
        tr = "üst geri buton"
    )
    SettingKey.GlassSearchBars -> Words(
        en = "Search bars field glass",
        it = "cerca campo",
        de = "suche suchen feld",
        es = "buscar campo",
        fr = "rechercher champ",
        pt = "pesquisar procurar campo",
        tr = "ara alan"
    )
    SettingKey.GlassNavBar -> Words(
        en = "Navigation bar tab glass bottom",
        it = "menu basso",
        de = "menü unten",
        es = "menú inferior",
        fr = "menu bas",
        pt = "menu inferior",
        tr = "menü alt"
    )
    SettingKey.GlassActionButtons -> Words(
        en = "Action buttons floating fab glass",
        it = "tasti fluttuanti",
        de = "schwebende knöpfe",
        es = "flotantes",
        fr = "flottants",
        pt = "flutuantes",
        tr = "yüzen buton"
    )
    SettingKey.GlassJiggle -> Words(
        en = "Wobbly pill on the bar jiggle wobble elastic glass navigation animation",
        it = "elastico oscilla navigazione animazione",
        de = "wackeln elastisch navigation animation",
        es = "elástico navegación animación",
        fr = "élastique navigation animation",
        pt = "elástico navegação animação",
        tr = "gezinme animasyon"
    )
    SettingKey.GlassWorkoutPanel -> Words(
        en = "Workout panel bottom hub glass",
        it = "basso",
        de = "unten",
        es = "inferior",
        fr = "bas",
        pt = "inferior",
        tr = "alt"
    )
    SettingKey.GlassWorkoutNav -> Words(
        en = "Workout navigation previous next arrows glass",
        it = "allenamento precedente successivo frecce",
        de = "training vorherige nächste pfeile",
        es = "entrenamiento anterior siguiente flechas",
        fr = "séance précédent suivant flèches",
        pt = "treino anterior seguinte setas",
        tr = "antrenman önceki sonraki oklar"
    )
    SettingKey.GlassSwitches -> Words(
        en = "Switches toggle toggles glass",
        it = "levette",
        de = "umschalter schieber",
        es = "conmutadores",
        fr = "bascules",
        pt = "botões",
        tr = "düğme"
    )
    SettingKey.GlassSliders -> Words(
        en = "Sliders slider thumb glass",
        it = "slider cursore",
        de = "schieberegler",
        es = "control",
        fr = "réglettes",
        pt = "controlo",
        tr = "sürgü"
    )
    SettingKey.GlassOverlays -> Words(
        en = "Sheets and dialogs windows popups menus glass blur",
        it = "menu dialoghi sfocatura",
        de = "fenster menüs unschärfe",
        es = "menús diálogos desenfoque",
        fr = "menus dialogues flou",
        pt = "menus diálogos desfoque",
        tr = "menü pencere bulanık"
    )

    SettingKey.TimerNotifications -> Words(
        en = "Timer Notifications rest alert countdown emom sound",
        it = "avvisi recupero pausa riposo emom suono",
        de = "benachrichtigung pause hinweis emom ton",
        es = "avisos descanso pausa emom sonido",
        fr = "alertes repos pause emom son",
        pt = "avisos descanso pausa emom som",
        tr = "uyarı dinlenme mola emom ses"
    )
    SettingKey.LockVibration -> Words(
        en = "Lock Screen Vibration vibrate haptic locked rest end",
        it = "vibra bloccato fine recupero riposo",
        de = "vibrieren gesperrt pause ende",
        es = "vibrar bloqueado fin descanso",
        fr = "vibrer verrouillé fin repos",
        pt = "vibrar bloqueado fim descanso ecrã",
        tr = "titret kilitli dinlenme"
    )
    SettingKey.LiveCard -> Words(
        en = "Workout live notification card activity activities lock screen dynamic island",
        it = "attività blocco schermata card",
        de = "aktivität sperrbildschirm karte",
        es = "actividad bloqueo pantalla tarjeta",
        fr = "activité verrouillage écran carte",
        pt = "atividade bloqueio ecrã tela cartão",
        tr = "etkinlik kilit ekranı kart"
    )
    SettingKey.LiveCardSetDone -> Words(
        en = "Set done during the set too button live notification lock screen",
        it = "pulsante notifica completa",
        de = "taste benachrichtigung sperrbildschirm",
        es = "botón notificación bloqueo",
        fr = "bouton notification verrouillage",
        pt = "botão notificação bloqueio",
        tr = "düğme bildirim kilit"
    )
    SettingKey.LiveCardAlert -> Words(
        en = "Separate alert at timer end watch band smartwatch notification",
        it = "orologio smartwatch band notifica",
        de = "uhr smartwatch band benachrichtigung",
        es = "reloj pulsera smartwatch notificación",
        fr = "montre bracelet smartwatch notification",
        pt = "relógio pulseira smartwatch notificação",
        tr = "saat bileklik bildirim"
    )
    SettingKey.KeepAwake -> Words(
        en = "On-time notification with the phone locked awake background live activity",
        it = "attivo sveglio background attività",
        de = "wach hintergrund aktivität",
        es = "despierto segundo plano actividad",
        fr = "éveillé arrière plan activité",
        pt = "acordado segundo plano atividade",
        tr = "uyanık arka plan etkinlik"
    )
    SettingKey.WarmupTimer -> Words(
        en = "Warmup Timer warm up countdown preparation",
        it = "scaldarsi conto rovescia",
        de = "aufwärmen warm countdown",
        es = "calentar cuenta atrás",
        fr = "échauffer compte rebours",
        pt = "aquecer contagem",
        tr = "ısın geri sayım"
    )
    SettingKey.MembershipAlerts -> Words(
        en = "Membership Alerts expiry gym subscription renewal reminder notification card",
        it = "abbonamento palestra rinnovo promemoria notifica tessera",
        de = "abo ablauf studio verlängerung benachrichtigung",
        es = "suscripción caducidad gimnasio renovación aviso cuota",
        fr = "expiration salle renouvellement rappel notification",
        pt = "mensalidade validade academia ginásio renovação aviso",
        tr = "abonelik bitiş salon yenileme hatırlatma"
    )
    SettingKey.MembershipLeadTime -> Words(
        en = "Lead Time days before expiry membership advance",
        it = "giorni prima scadenza abbonamento anticipo",
        de = "tage vorher ablauf mitgliedschaft",
        es = "días antes caducidad membresía",
        fr = "jours avant expiration abonnement",
        pt = "dias antes validade assinatura",
        tr = "gün önce bitiş üyelik"
    )
}
