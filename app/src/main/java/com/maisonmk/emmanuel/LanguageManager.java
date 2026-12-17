package com.maisonmk.emmanuel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.EditText;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Four-language localization for Maison MK's complete in-app interface. */
public final class LanguageManager {
    public static final String[] CODES = {"fr", "en", "sw", "rn"};
    public static final String[] NAMES = {"Français", "English", "Kiswahili", "Ikirundi"};
    private static final String PREFS = "maisonmk_preferences";
    private static final String KEY = "app_language";
    private static final Map<String, String[]> WORDS = new HashMap<>();

    static {
        // Each row: English source, French, English, Kiswahili, Kirundi.
        // Android resource phrases are also listed verbatim so an already-open screen can
        // switch languages without needing to be recreated first.
        add("Learn public secretary skills online", "Apprenez les compétences de secrétariat en ligne", "Learn public secretary skills online", "Jifunze ujuzi wa ukatibu mtandaoni", "Iga ubumenyi bwo kuba umunyamabanga kuri internet");
        add("Welcome back", "Bon retour", "Welcome back", "Karibu tena", "Turakugarukiye neza");
        add("Create your account", "Créer votre compte", "Create your account", "Fungua akaunti yako", "Fungura konti yawe");
        add("Log in", "Se connecter", "Log in", "Ingia", "Kwinjira");
        add("Register", "S’inscrire", "Register", "Jisajili", "Kwiyandikisha");
        add("No account? Register", "Pas de compte ? S’inscrire", "No account? Register", "Huna akaunti? Jisajili", "Nta konti ufise? Iyandikishe");
        add("Already registered? Log in", "Déjà inscrit ? Se connecter", "Already registered? Log in", "Tayari umejisajili? Ingia", "Wamaze kwiyandikisha? Injira");
        add("Full name", "Nom complet", "Full name", "Jina kamili", "Amazina yose");
        add("Email address", "Adresse e-mail", "Email address", "Anwani ya barua pepe", "Aderesi ya imeri");
        add("Password", "Mot de passe", "Password", "Nenosiri", "Ijambobanga");
        add("Confirm password", "Confirmer le mot de passe", "Confirm password", "Thibitisha nenosiri", "Subiramwo ijambobanga");
        add("Privacy Policy", "Politique de confidentialité", "Privacy Policy", "Sera ya faragha", "Amategeko y’ibanga");
        add("Terms of Service", "Conditions d’utilisation", "Terms of Service", "Masharti ya huduma", "Amategeko yo gukoresha");
        add("Last updated: ", "Dernière mise à jour : ", "Last updated: ", "Ilisasishwa mwisho: ", "Vyahinduwe ubwa nyuma: ");
        add("1. What we collect", "1. Ce que nous collectons", "1. What we collect", "1. Tunachokusanya", "1. Ivyo dukoranya");
        add("2. Why we use it", "2. Pourquoi nous les utilisons", "2. Why we use it", "2. Kwa nini tunavitumia", "2. Igituma tubikoresha");
        add("3. Who can see it", "3. Qui peut les consulter", "3. Who can see it", "3. Ni nani anayeweza kuviona", "3. Uwushobora kubibona");
        add("4. Where it is stored and how it is protected", "4. Où les données sont stockées et comment elles sont protégées", "4. Where it is stored and how it is protected", "4. Mahali yanapohifadhiwa na jinsi yanavyolindwa", "4. Aho bibikwa n'ingene bikingirwa");
        add("5. Permissions", "5. Autorisations", "5. Permissions", "5. Ruhusa", "5. Uruhusha");
        add("6. Bug reports", "6. Signalement des problèmes", "6. Bug reports", "6. Kuripoti hitilafu", "6. Kumenyesha ibibazo");
        add("7. How long we keep it", "7. Pendant combien de temps nous les conservons", "7. How long we keep it", "7. Muda tunaohifadhi taarifa", "7. Igihe tubibika");
        add("8. Your choices", "8. Vos choix", "8. Your choices", "8. Chaguo zako", "8. Ivyo ushobora guhitamwo");
        add("9. Children", "9. Enfants", "9. Children", "9. Watoto", "9. Abana");
        add("10. Changes to this policy", "10. Modifications de cette politique", "10. Changes to this policy", "10. Mabadiliko ya sera hii", "10. Ihindurwa ry'aya mategeko");
        add("11. Contact", "11. Contact", "11. Contact", "11. Mawasiliano", "11. Aho twoboneka");
        add("1. The service", "1. Le service", "1. The service", "1. Huduma", "1. Igikorwa");
        add("2. Your account", "2. Votre compte", "2. Your account", "2. Akaunti yako", "2. Konti yawe");
        add("3. Acceptable use", "3. Utilisation acceptable", "3. Acceptable use", "3. Matumizi yanayokubalika", "3. Gukoresha mu buryo bwemewe");
        add("4. Your content", "4. Votre contenu", "4. Your content", "4. Maudhui yako", "4. Ivyo wanditse canke washizeko");
        add("5. Course material", "5. Matériel pédagogique", "5. Course material", "5. Nyenzo za kozi", "5. Ibikoresho vy'inyigisho");
        add("6. Moderation", "6. Modération", "6. Moderation", "6. Usimamizi wa maudhui", "6. Kugenzura ibishirwa kuri porogarama");
        add("7. Learning and results", "7. Apprentissage et résultats", "7. Learning and results", "7. Kujifunza na matokeo", "7. Kwiga n'ivyavuye mu kwiga");
        add("8. Availability", "8. Disponibilité", "8. Availability", "8. Upatikanaji wa huduma", "8. Kuboneka kw'igikorwa");
        add("9. Limit of liability", "9. Limitation de responsabilité", "9. Limit of liability", "9. Kikomo cha uwajibikaji", "9. Imipaka y'ibibazwa");
        add("10. Ending your account", "10. Fermeture de votre compte", "10. Ending your account", "10. Kufunga akaunti yako", "10. Guhagarika konti yawe");
        add("11. Changes", "11. Modifications", "11. Changes", "11. Mabadiliko", "11. Ihindurwa");
        add("12. Privacy", "12. Confidentialité", "12. Privacy", "12. Faragha", "12. Ibanga");
        add("13. Contact", "13. Contact", "13. Contact", "13. Mawasiliano", "13. Aho twoboneka");
        add("Time to study", "C’est l’heure d’étudier", "Time to study", "Wakati wa kujifunza", "Ni igihe co kwiga");
        add("Your courses are waiting. Start a lesson for a few minutes.", "Vos cours vous attendent. Commencez une leçon pendant quelques minutes.", "Your courses are waiting. Start a lesson for a few minutes.", "Kozi zako zinakusubiri. Anza somo kwa dakika chache.", "Inyigisho zawe zirakurindiriye. Tangura isomo mu minuta mike.");
        add("Small steps, big results", "De petits pas, de grands résultats", "Small steps, big results", "Hatua ndogo, matokeo makubwa", "Intambwe nto, ivyiza bikomeye");
        add("Open a video or a document and start a new streak.", "Ouvrez une vidéo ou un document et commencez une nouvelle série.", "Open a video or a document and start a new streak.", "Fungua video au hati na uanze mfululizo mpya.", "Fungura video canke inyandiko utangure uruhererekane rushasha.");
        add("Ready to learn something new?", "Prêt à apprendre quelque chose de nouveau ?", "Ready to learn something new?", "Uko tayari kujifunza jambo jipya?", "Witeguye kwiga ikintu gishasha?");
        add("Pick up where you left off in Maison MK.", "Reprenez là où vous vous êtes arrêté dans Maison MK.", "Pick up where you left off in Maison MK.", "Endelea pale ulipoishia katika Maison MK.", "Bandanya aho wahagarariye muri Maison MK.");
        add("Just a few minutes today and you keep going.", "Quelques minutes aujourd’hui suffisent pour continuer.", "Just a few minutes today and you keep going.", "Dakika chache tu leo zitakusaidia kuendelea.", "Iminota mike gusa uyu munsi iragufasha kubandanya.");
        add("Sent you a photo", "Vous a envoyé une photo", "Sent you a photo", "Amekutumia picha", "Yakurungikiye ifoto");
        add("Offline downloads", "Téléchargements hors ligne", "Offline downloads", "Vipakuliwa vya nje ya mtandao", "Ivyo wavanye udakoresheje internet");
        add("Progress of lessons saved for offline use", "Progression des leçons enregistrées hors ligne", "Progress of lessons saved for offline use", "Maendeleo ya masomo yaliyohifadhiwa nje ya mtandao", "Iterambere ry'inyigisho zabitswe udakoresheje internet");
        add("Courses, videos, chat and premium updates", "Actualités des cours, vidéos, discussions et offres premium", "Courses, videos, chat and premium updates", "Taarifa za kozi, video, gumzo na huduma za premium", "Amakuru y'inyigisho, amavideo, ibiganiro n'ibijanye na premium");
        add("Log out", "Se déconnecter", "Log out", "Toka", "Gusohoka");
        add("Payment history", "Historique des paiements", "Payment history", "Historia ya malipo", "Amateka y’amahera yishuwe");
        add("HELP & FEEDBACK", "AIDE ET COMMENTAIRES", "HELP & FEEDBACK", "MSAADA NA MAONI", "UBUFASHA N’IVYIYUMVIRO");
        add("‹ Back", "‹ Retour", "‹ Back", "‹ Rudi", "‹ Subira inyuma");
        add("←  Back", "←  Retour", "←  Back", "←  Rudi", "←  Subira inyuma");
        add("← Back", "← Retour", "← Back", "← Rudi", "← Subira inyuma");
        add("Back", "Retour", "Back", "Rudi", "Subira inyuma");
        add("Back to login", "Retour à la connexion", "Back to login", "Rudi kwenye kuingia", "Subira ku kwinjira");
        add("Back to the course", "Retour au cours", "Back to the course", "Rudi kwenye kozi", "Subira ku nyigisho");
        add("Back to my result", "Retour à mon résultat", "Back to my result", "Rudi kwenye matokeo yangu", "Subira ku vyavuye mu kibazo");
        add("Welcome back", "Bon retour", "Welcome back", "Karibu tena", "Turakugarukiye neza");
        add("Welcome back,", "Bon retour,", "Welcome back,", "Karibu tena,", "Turakugarukiye neza,");
        add("Sign in to continue learning", "Connectez-vous pour continuer à apprendre", "Sign in to continue learning", "Ingia ili uendelee kujifunza", "Injira kugira ubandanye kwiga");
        add("Enter your email", "Saisissez votre e-mail", "Enter your email", "Weka barua pepe yako", "Shiramwo imeri yawe");
        add("Enter your password", "Saisissez votre mot de passe", "Enter your password", "Weka nenosiri lako", "Shiramwo ijambobanga ryawe");
        add("Enter your full name", "Saisissez votre nom complet", "Enter your full name", "Weka jina lako kamili", "Shiramwo amazina yawe yose");
        add("Enter a valid email", "Saisissez une adresse e-mail valide", "Enter a valid email", "Weka anwani sahihi ya barua pepe", "Shiramwo aderesi y'imeli yemewe");
        add("At least 6 characters", "Au moins 6 caractères", "At least 6 characters", "Angalau herufi 6", "N'imiburiburi inyuguti 6");
        add("Passwords do not match", "Les mots de passe ne correspondent pas", "Passwords do not match", "Nenosiri hazifanani", "Amabanga ntiyahuye");
        add("Enter the 6-digit code", "Saisissez le code à 6 chiffres", "Enter the 6-digit code", "Weka msimbo wa tarakimu 6", "Shiramwo kode y'imibare 6");
        add("Enter the title", "Saisissez le titre", "Enter the title", "Weka kichwa", "Shiramwo umutwe");
        add("Enter a title", "Saisissez un titre", "Enter a title", "Weka kichwa", "Shiramwo umutwe");
        add("The link must start with https://", "Le lien doit commencer par https://", "The link must start with https://", "Kiungo lazima kianze na https://", "Ihuza ritegerezwa gutangura na https://");
        add("Write a short summary", "Rédigez un bref résumé", "Write a short summary", "Andika muhtasari mfupi", "Andika incamake ngufi");
        add("Describe what happened", "Décrivez ce qui s’est passé", "Describe what happened", "Eleza kilichotokea", "Sigura ivyabaye");
        add("This email does not look right", "Cette adresse e-mail ne semble pas correcte", "This email does not look right", "Anwani hii ya barua pepe haionekani kuwa sahihi", "Iyi aderesi y'imeli isa n'iyitari yo");
        add("Welcome to Maison MK!", "Bienvenue chez Maison MK !", "Welcome to Maison MK!", "Karibu Maison MK!", "Murakaza neza kuri Maison MK!");
        add("Create your account", "Créez votre compte", "Create your account", "Fungua akaunti yako", "Fungura konti yawe");
        add("Full name", "Nom complet", "Full name", "Jina kamili", "Amazina yose");
        add("Email address", "Adresse e-mail", "Email address", "Anwani ya barua pepe", "Aderesi ya imeri");
        add("Password", "Mot de passe", "Password", "Nenosiri", "Ijambobanga");
        add("Confirm password", "Confirmer le mot de passe", "Confirm password", "Thibitisha nenosiri", "Subiramwo ijambobanga");
        add("Phone number", "Numéro de téléphone", "Phone number", "Nambari ya simu", "Nomero ya telefone");
        add("City / country", "Ville / pays", "City / country", "Jiji / nchi", "Igisagara / igihugu");
        add("Profession", "Profession", "Profession", "Taaluma", "Umwuga");
        add("About you", "À propos de vous", "About you", "Kuhusu wewe", "Ivyerekeye wewe");
        add("Change photo", "Changer la photo", "Change photo", "Badilisha picha", "Hindura ifoto");
        add("Save profile", "Enregistrer le profil", "Save profile", "Hifadhi wasifu", "Bika umwirondoro");
        add("My profile", "Mon profil", "My profile", "Wasifu wangu", "Umwirondoro wanje");
        add("Profile picture", "Photo de profil", "Profile picture", "Picha ya wasifu", "Ifoto y'umwirondoro");
        add("Photo updated", "Photo mise à jour", "Photo updated", "Picha imesasishwa", "Ifoto yahinduwe");
        add("Profile saved", "Profil enregistré", "Profile saved", "Wasifu umehifadhiwa", "Umwirondoro wabitswe");
        add("Settings", "Paramètres", "Settings", "Mipangilio", "Amagenamiterere");
        add("Language", "Langue", "Language", "Lugha", "Ururimi");
        add("🌐  Language / Langue / Lugha / Ururimi", "🌐  Langue", "🌐  Language", "🌐  Lugha", "🌐  Ururimi");
        add("Choose your language", "Choisissez votre langue", "Choose your language", "Chagua lugha yako", "Hitamwo ururimi rwawe");
        add("ACCOUNT", "COMPTE", "ACCOUNT", "AKAUNTI", "KONTI");
        add("Edit profile", "Modifier le profil", "Edit profile", "Hariri wasifu", "Hindura umwirondoro");
        add("Payment history", "Historique des paiements", "Payment history", "Historia ya malipo", "Amateka y'amahera yishuwe");
        add("My certificates", "Mes certificats", "My certificates", "Vyeti vyangu", "Impamyabushobozi zanje");
        add("HELP & FEEDBACK", "AIDE ET COMMENTAIRES", "HELP & FEEDBACK", "MSAADA NA MAONI", "UBUFASHA N'IVYIYUMVIRO");
        add("Report a bug", "Signaler un problème", "Report a bug", "Ripoti hitilafu", "Menyesha ikibazo");
        add("Report a bug (with screenshots)", "Signaler un problème (avec captures d'écran)", "Report a bug (with screenshots)", "Ripoti hitilafu (pamoja na picha za skrini)", "Menyesha ikibazo (hamwe n'amafoto ya écran)");
        add("LEGAL", "MENTIONS LÉGALES", "LEGAL", "SHERIA", "AMATEGEKO");
        add("Privacy Policy", "Politique de confidentialité", "Privacy Policy", "Sera ya faragha", "Amategeko y'ibanga");
        add("Terms of Service", "Conditions d'utilisation", "Terms of Service", "Masharti ya huduma", "Amategeko yo gukoresha");
        add("STUDY", "ÉTUDES", "STUDY", "MASOMO", "INYIGISHO");
        add("STORAGE", "STOCKAGE", "STORAGE", "HIFADHI", "UBUBIKO");
        add("ABOUT", "À PROPOS", "ABOUT", "KUHUSU", "IVYEREKEYE");
        add("My notes", "Mes notes", "My notes", "Maelezo yangu", "Utwo nanditse");
        add("🔖  My notes and bookmarks", "🔖  Mes notes et favoris", "🔖  My notes and bookmarks", "🔖  Maelezo na vialamisho vyangu", "🔖  Utwo nanditse n'ivyo nabitse");
        add("My downloads", "Mes téléchargements", "My downloads", "Vipakuliwa vyangu", "Ivyo navanye");
        add("My downloads (saved videos and PDFs)", "Mes téléchargements (vidéos et PDF enregistrés)", "My downloads (saved videos and PDFs)", "Vipakuliwa vyangu (video na PDF zilizohifadhiwa)", "Ivyo navanye (amavideo na PDF nabitse)");
        add("Clear all", "Tout effacer", "Clear all", "Futa vyote", "Siba vyose");
        add("Clear saved course list and downloaded PDFs", "Effacer la liste des cours enregistrés et les PDF téléchargés", "Clear saved course list and downloaded PDFs", "Futa orodha ya kozi zilizohifadhiwa na PDF zilizopakuliwa", "Siba urutonde rw'inyigisho zabitswe na PDF zavanywe");
        add("Notifications", "Notifications", "Notifications", "Arifa", "Ibimenyeshwa");
        add("Mark all read", "Tout marquer comme lu", "Mark all read", "Weka zote kuwa zimesomwa", "Shira vyose ko vyasomwe");
        add("⚙  Notification and reminder settings", "⚙  Paramètres des notifications et rappels", "⚙  Notification and reminder settings", "⚙  Mipangilio ya arifa na vikumbusho", "⚙  Amagenamiterere y'ibimenyeshwa n'ivyibutsa");
        add("Daily study reminder:", "Rappel d'étude quotidien :", "Daily study reminder:", "Kikumbusho cha masomo ya kila siku:", "Icibutsa c'inyigisho ca buri musi:");
        add("Daily study reminder: ", "Rappel d'étude quotidien : ", "Daily study reminder: ", "Kikumbusho cha masomo ya kila siku: ", "Icibutsa c'inyigisho ca buri musi: ");
        add("ON", "ACTIVÉ", "ON", "IMEWASHWA", "BIRAKORA");
        add("OFF", "DÉSACTIVÉ", "OFF", "IMEZIMWA", "NTIBIKORA");
        add("(tap to change)", "(touchez pour modifier)", "(tap to change)", "(gusa ili kubadilisha)", "(kanda kugira uhindure)");
        add("Remind me at", "Me rappeler à", "Remind me at", "Nikumbushe saa", "Unyibutse isaha ya");
        add("Ask before downloading on mobile data:", "Demander avant de télécharger avec les données mobiles :", "Ask before downloading on mobile data:", "Uliza kabla ya kupakua kwa data ya simu:", "Banza ubaze imbere yo gukura ukoresheje internet ya telefone:");
        add("Saved course list and downloaded PDFs cleared. They will reload from the server.", "La liste des cours enregistrés et les PDF téléchargés ont été effacés. Ils seront rechargés depuis le serveur.", "Saved course list and downloaded PDFs cleared. They will reload from the server.", "Orodha ya kozi zilizohifadhiwa na PDF zilizopakuliwa zimefutwa. Zitatolewa tena kutoka kwenye seva.", "Urutonde rw'inyigisho zabitswe na PDF zavanywe vyasibwe. Bizongera kuva kuri server.");
        add("No email app found on this phone.", "Aucune application e-mail trouvée sur ce téléphone.", "No email app found on this phone.", "Hakuna programu ya barua pepe kwenye simu hii.", "Nta porogarama ya imeri iri kuri iyi telefone.");
        add("Log out of Maison MK?", "Se déconnecter de Maison MK ?", "Log out of Maison MK?", "Utoke kwenye Maison MK?", "Ushaka kuva muri Maison MK?");
        add("Log out", "Se déconnecter", "Log out", "Toka", "Sohoka");
        add("Cancel", "Annuler", "Cancel", "Ghairi", "Kureka");
        add("Save", "Enregistrer", "Save", "Hifadhi", "Bika");
        add("Delete", "Supprimer", "Delete", "Futa", "Siba");
        add("Remove", "Retirer", "Remove", "Ondoa", "Kuraho");
        add("Remove all", "Tout retirer", "Remove all", "Ondoa vyote", "Kuraho vyose");
        add("Keep", "Conserver", "Keep", "Baki", "Bika");
        add("Keep uploading", "Continuer le téléversement", "Keep uploading", "Endelea kupakia", "Bandanya gushirako");
        add("Cancel upload", "Annuler le téléversement", "Cancel upload", "Ghairi upakiaji", "Reka gushirako");
        add("Cancel upload?", "Annuler le téléversement ?", "Cancel upload?", "Ughairi upakiaji?", "Ureke gushirako?");
        add("Try again", "Réessayer", "Try again", "Jaribu tena", "Subira ugerageze");
        add("Please wait...", "Veuillez patienter...", "Please wait...", "Tafadhali subiri...", "Rindira gatoyi...");
        add("Please wait, the upload is running.", "Veuillez patienter, le téléversement est en cours.", "Please wait, the upload is running.", "Tafadhali subiri, upakiaji unaendelea.", "Rindira gatoyi, gushirako biriko birakorwa.");
        add("Loading...", "Chargement...", "Loading...", "Inapakia...", "Biriko birafunguka...");
        add("Loading", "Chargement", "Loading", "Inapakia", "Biriko birafunguka");
        add("Loading…", "Chargement…", "Loading…", "Inapakia…", "Biriko birafunguka…");
        add("Uploading...", "Téléversement...", "Uploading...", "Inapakia...", "Biriko birashirwako...");
        add("Uploading", "Téléversement", "Uploading", "Inapakia", "Biriko birashirwako");
        add("Opening document...", "Ouverture du document...", "Opening document...", "Inafungua hati...", "Biriko birafungura inyandiko...");
        add("Opening…", "Ouverture…", "Opening…", "Inafungua…", "Biriko birafungura…");
        add("Downloading...", "Téléchargement...", "Downloading...", "Inapakua...", "Biriko biravanywa...");
        add("Searching...", "Recherche...", "Searching...", "Inatafuta...", "Biriko birarondera...");
        add("Thinking...", "Réflexion...", "Thinking...", "Inafikiri...", "Biriko biriyumvira...");
        add("Online", "En ligne", "Online", "Mtandaoni", "Kuri internet");
        add("Copy", "Copier", "Copy", "Nakili", "Koporora");
        add("Copied", "Copié", "Copied", "Imenakiliwa", "Vyakopewe");
        add("Copied ✓", "Copié ✓", "Copied ✓", "Imenakiliwa ✓", "Vyakopewe ✓");
        add("Send", "Envoyer", "Send", "Tuma", "Rungika");
        add("Send a photo", "Envoyer une photo", "Send a photo", "Tuma picha", "Rungika ifoto");
        add("Send voice message", "Envoyer un message vocal", "Send voice message", "Tuma ujumbe wa sauti", "Rungika ubutumwa bw'ijwi");
        add("Record a voice message", "Enregistrer un message vocal", "Record a voice message", "Rekodi ujumbe wa sauti", "Andika ubutumwa bw'ijwi");
        add("Write a message...", "Écrire un message...", "Write a message...", "Andika ujumbe...", "Andika ubutumwa...");
        add("Write a comment...", "Écrire un commentaire...", "Write a comment...", "Andika maoni...", "Andika iciyumviro...");
        add("Write your reply...", "Écrivez votre réponse...", "Write your reply...", "Andika jibu lako...", "Andika inyishu yawe...");
        add("Ask the teacher about this lesson...", "Posez une question à l'enseignant sur cette leçon...", "Ask the teacher about this lesson...", "Muulize mwalimu kuhusu somo hili...", "Baza umwigisha ivyerekeye iri somo...");
        add("Write a note (optional)", "Écrire une note (facultatif)", "Write a note (optional)", "Andika dokezo (si lazima)", "Andika akantu (si ngombwa)");
        add("Chat", "Discussion", "Chat", "Gumzo", "Ubutumwa");
        add("New chat", "Nouvelle discussion", "New chat", "Gumzo jipya", "Ubutumwa bushasha");
        add("Start chat", "Démarrer la discussion", "Start chat", "Anza gumzo", "Tangu ubutumwa");
        add("Change", "Modifier", "Change", "Badilisha", "Hindura");
        add("Choose your username", "Choisissez votre nom d'utilisateur", "Choose your username", "Chagua jina lako la mtumiaji", "Hitamwo izina ukoresha");
        add("Username, for example mary_k", "Nom d'utilisateur, par exemple mary_k", "Username, for example mary_k", "Jina la mtumiaji, mfano mary_k", "Izina ukoresha, akarorero mary_k");
        add("Friend's username", "Nom d'utilisateur de l'ami", "Friend's username", "Jina la mtumiaji la rafiki", "Izina ry'uwugenzi ukoresha");
        add("Your username:", "Votre nom d'utilisateur :", "Your username:", "Jina lako la mtumiaji:", "Izina ukoresha:");
        add("Choose the PDF", "Choisir le PDF", "Choose the PDF", "Chagua PDF", "Hitamwo PDF");
        add("Choose another PDF", "Choisir un autre PDF", "Choose another PDF", "Chagua PDF nyingine", "Hitamwo iyindi PDF");
        add("Choose another cover", "Choisir une autre couverture", "Choose another cover", "Chagua jalada jingine", "Hitamwo urupapuro rw'imbere urundi");
        add("Choose a cover", "Choisir une couverture", "Choose a cover", "Chagua jalada", "Hitamwo urupapuro rw'imbere");
        add("Choose a video from this phone", "Choisir une vidéo sur ce téléphone", "Choose a video from this phone", "Chagua video kwenye simu hii", "Hitamwo video iri muri iyi telefone");
        add("No PDF chosen (max 50 MB)", "Aucun PDF choisi (max. 50 Mo)", "No PDF chosen (max 50 MB)", "Hakuna PDF iliyochaguliwa (kiwango cha juu MB 50)", "Nta PDF yahisemwo (ntirenge MB 50)");
        add("No file chosen", "Aucun fichier choisi", "No file chosen", "Hakuna faili lililochaguliwa", "Nta dosiye yahisemwo");
        add("No pictures yet", "Aucune image pour le moment", "No pictures yet", "Bado hakuna picha", "Nta mafoto arahari");
        add("No video chosen", "Aucune vidéo choisie", "No video chosen", "Hakuna video iliyochaguliwa", "Nta video yahisemwo");
        add("Files", "Fichiers", "Files", "Faili", "Amadosiye");
        add("Albums", "Albums", "Albums", "Albamu", "Ama-alubumu");
        add("Saving... ", "Enregistrement... ", "Saving... ", "Inahifadhi... ", "Biriko birabika... ");
        add("Saving...", "Enregistrement...", "Saving...", "Inahifadhi...", "Biriko birabika...");
        add("Uploading your video...", "Téléversement de votre vidéo...", "Uploading your video...", "Inapakia video yako...", "Biriko birashirako video yawe...");
        add("Almost done...", "Presque terminé...", "Almost done...", "Karibu kukamilika...", "Biriko birahera...");
        add("No comments yet.", "Aucun commentaire pour le moment.", "No comments yet.", "Bado hakuna maoni.", "Nta vyiyumviro birabaho.");
        add("No questions yet.", "Aucune question pour le moment.", "No questions yet.", "Bado hakuna maswali.", "Nta bibazo birabaho.");
        add("Final test", "Test final", "Final test", "Mtihani wa mwisho", "Ikizami ca nyuma");
        add("Watched - watch again", "Regardé - regarder à nouveau", "Watched - watch again", "Imetazamwa - tazama tena", "Vyaramaze kurabwa - subira urabe");
        add("Resume video from", "Reprendre la vidéo à partir de", "Resume video from", "Endelea kutazama video kutoka", "Bandanya urabe video uhereye kuri");
        add("Course completed - tap to undo", "Cours terminé - touchez pour annuler", "Course completed - tap to undo", "Kozi imekamilika - gusa kufuta", "Inyigisho yaheze - kanda kugira uhagarike");
        add("Mark course as complete", "Marquer le cours comme terminé", "Mark course as complete", "Weka kozi kuwa imekamilika", "Shira ko inyigisho yaheze");
        add("Waiting...", "En attente...", "Waiting...", "Inasubiri...", "Birarindiriwe...");
        add("Share", "Partager", "Share", "Shiriki", "Sangiza abandi");
        add("Refresh status", "Actualiser le statut", "Refresh status", "Onyesha hali upya", "Subiramwo uko vyifashe");
        add("Files", "Fichiers", "Files", "Faili", "Amadosiye");
        add("Allow access", "Autoriser l’accès", "Allow access", "Ruhusu ufikiaji", "Emera gushikira");
        add("Choose another PDF", "Choisir un autre PDF", "Choose another PDF", "Chagua PDF nyingine", "Hitamwo iyindi PDF");
        add("Choose another cover", "Choisir une autre couverture", "Choose another cover", "Chagua jalada jingine", "Hitamwo urundi rupapuro rw'imbere");
        add("Add more screenshots", "Ajouter d’autres captures d’écran", "Add more screenshots", "Ongeza picha zaidi za skrini", "Ongerako ayandi mafoto ya écran");
        add("No pictures yet (add at least 1)", "Aucune image pour le moment (ajoutez-en au moins 1)", "No pictures yet (add at least 1)", "Bado hakuna picha (ongeza angalau 1)", "Nta mafoto arahari (ongerako n'imiburiburi 1)");
        add("Liked", "Aimé", "Liked", "Umependa", "Warakunze");
        add("Watched", "Regardé", "Watched", "Imetazamwa", "Vyabonetse");
        add("Today", "Aujourd’hui", "Today", "Leo", "Uyu munsi");
        add("Home", "Accueil", "Home", "Nyumbani", "Ahabanza");
        add("Videos", "Vidéos", "Videos", "Video", "Amavideo");
        add("Profile", "Profil", "Profile", "Wasifu", "Umwirondoro");
        add("Comments", "Commentaires", "Comments", "Maoni", "Ivyiyumviro");
        add("Liked", "Aimé", "Liked", "Umependa", "Warakunze");
        add("New quiz", "Nouveau quiz", "New quiz", "Jaribio jipya", "Ikibazo gishasha");
        add("Edit quiz", "Modifier le quiz", "Edit quiz", "Hariri jaribio", "Hindura ikibazo");
        add("Close", "Fermer", "Close", "Funga", "Funga");
        add("Again", "Encore", "Again", "Tena", "Kandi");
        add("Edit note", "Modifier la note", "Edit note", "Hariri dokezo", "Hindura akandiko");
        add("Add note", "Ajouter une note", "Add note", "Ongeza dokezo", "Ongerako akandiko");
        add("Read the PDF", "Lire le PDF", "Read the PDF", "Soma PDF", "Soma PDF");
        add("Unlock (PRO)", "Débloquer (PRO)", "Unlock (PRO)", "Fungua (PRO)", "Fungura (PRO)");
        add("Open chat", "Ouvrir la discussion", "Open chat", "Fungua gumzo", "Fungura ubutumwa");
        add("Tap to practise again", "Touchez pour vous entraîner à nouveau", "Tap to practise again", "Gusa kufanya mazoezi tena", "Kanda wongere wimenyereze");
        add("Time ran out.", "Le temps est écoulé.", "Time ran out.", "Muda umeisha.", "Igihe carangiye.");
        add("Attempts left:", "Tentatives restantes :", "Attempts left:", "Majaribio yaliyobaki:", "Igerageza zisigaye:");
        add("Locked · pass the lesson quizzes first", "Verrouillé · réussissez d’abord les quiz des leçons", "Locked · pass the lesson quizzes first", "Imefungwa · faulu kwanza majaribio ya masomo", "Ifunze · banza utsinde ibibazo vy'inyigisho");
        // Keep exact spellings aligned with all Android locale string resources.
        add("Create your account", "Créer votre compte", "Create your account", "Fungua akaunti yako", "Fungura konti yawe");
        add("Terms of Service", "Conditions d’utilisation", "Terms of Service", "Masharti ya huduma", "Amategeko yo gukoresha");
        add("Log out", "Se déconnecter", "Log out", "Toka", "Gusohoka");
        add("Payment history", "Historique des paiements", "Payment history", "Historia ya malipo", "Amateka y’amahera yishuwe");
        add("HELP & FEEDBACK", "AIDE ET COMMENTAIRES", "HELP & FEEDBACK", "MSAADA NA MAONI", "UBUFASHA N’IVYIYUMVIRO");
        add("Privacy Policy", "Politique de confidentialité", "Privacy Policy", "Sera ya faragha", "Amategeko y’ibanga");
        add("Allow access", "Autoriser l'accès", "Allow access", "Ruhusu ufikiaji", "Emera gushikira");
        add("Open camera", "Ouvrir l'appareil photo", "Open camera", "Fungua kamera", "Fungura kamera");
        add("Retake", "Reprendre", "Retake", "Piga tena", "Subira ufate ifoto");
        add("Use photo", "Utiliser la photo", "Use photo", "Tumia picha", "Koresha ifoto");
        add("Share", "Partager", "Share", "Shiriki", "Sangira");
        add("Open with another app", "Ouvrir avec une autre application", "Open with another app", "Fungua kwa programu nyingine", "Fungura ukoresheje iyindi porogarama");
        add("Search courses, videos, books, people", "Rechercher des cours, vidéos, livres et personnes", "Search courses, videos, books, people", "Tafuta kozi, video, vitabu na watu", "Rondera inyigisho, amavideo, ibitabu n'abantu");
        add("Search a book or an author", "Rechercher un livre ou un auteur", "Search a book or an author", "Tafuta kitabu au mwandishi", "Rondera igitabu canke uwakanditse");
        add("Type at least 1 character to search.", "Saisissez au moins 1 caractère pour rechercher.", "Type at least 1 character to search.", "Andika angalau herufi 1 kutafuta.", "Andika nibura inyuguti 1 kugira urondere.");
        add("Could not search. Check your connection.", "Recherche impossible. Vérifiez votre connexion.", "Could not search. Check your connection.", "Imeshindikana kutafuta. Angalia muunganisho wako.", "Ntibishobotse kurondera. Raba internet yawe.");
        add("Library", "Bibliothèque", "Library", "Maktaba", "Isomero");
        add("Library (PDF books)", "Bibliothèque (livres PDF)", "Library (PDF books)", "Maktaba (vitabu vya PDF)", "Isomero (ibitabu vya PDF)");
        add("Video lessons", "Leçons vidéo", "Video lessons", "Masomo ya video", "Inyigisho z'amavideo");
        add("Watch video lessons", "Regarder les leçons vidéo", "Watch video lessons", "Tazama masomo ya video", "Raba inyigisho z'amavideo");
        add("Watch the course video", "Regarder la vidéo du cours", "Watch the course video", "Tazama video ya kozi", "Raba video y'inyigisho");
        add("Course", "Cours", "Course", "Kozi", "Inyigisho");
        add("Courses", "Cours", "Courses", "Kozi", "Inyigisho");
        add("Courses", "Cours", "Courses", "Kozi", "Inyigisho");
        add("COURSES", "COURS", "COURSES", "KOZI", "INYIGISHO");
        add("Admin console", "Console administrateur", "Admin console", "Kituo cha msimamizi", "Umuyobozi: ikibanza c'imirimo");
        add("Everything you manage, in one place", "Tout ce que vous gérez, au même endroit", "Everything you manage, in one place", "Kila unachosimamia, mahali pamoja", "Vyose uyobora, ahantu hamwe");
        add("AI Studio", "Studio IA", "AI Studio", "Studio ya AI", "Studio ya AI");
        add("Build a whole course with AI in minutes", "Créez un cours complet avec l'IA en quelques minutes", "Build a whole course with AI in minutes", "Tengeneza kozi nzima kwa AI ndani ya dakika", "Tegura isomo ryose na AI mu miniti nkeya");
        add("Create a new course", "Créer un nouveau cours", "Create a new course", "Tengeneza kozi mpya", "Tegura inyigisho nshasha");
        add("Add a video", "Ajouter une vidéo", "Add a video", "Ongeza video", "Ongerako video");
        add("Upload a lesson", "Téléverser une leçon", "Upload a lesson", "Pakia somo", "Shiraho isomo");
        add("Schedule on Google Meet", "Planifier sur Google Meet", "Schedule on Google Meet", "Panga kwenye Google Meet", "Teganya kuri Google Meet");
        add("Activate a student", "Activer un étudiant", "Activate a student", "Washa mwanafunzi", "Fungurira umunyeshure");
        add("Book orders", "Commandes de livres", "Book orders", "Maagizo ya vitabu", "Ibitabu vyasavwe");
        add("List view", "Vue en liste", "List view", "Mwonekano wa orodha", "Ishusho y'urutonde");
        add("Grid view", "Vue en grille", "Grid view", "Mwonekano wa gridi", "Ishusho y'amakare");
        add("No courses yet. Tap \"Add a course\" in the Admin console to create the first one.", "Aucun cours pour le moment. Touchez « Ajouter un cours » dans la console administrateur pour créer le premier.", "No courses yet. Tap \"Add a course\" in the Admin console to create the first one.", "Hakuna kozi bado. Gusa \"Ongeza kozi\" kwenye kituo cha msimamizi kutengeneza ya kwanza.", "Nta nyigisho zihari. Kanda \"Ongerako inyigisho\" mu kibanza c'umuyobozi kugira utegure iya mbere.");
        add("My courses", "Mes cours", "My courses", "Kozi zangu", "Inyigisho zanje");
        add("Course title", "Titre du cours", "Course title", "Jina la kozi", "Izina ry'inyigisho");
        add("Add a course", "Ajouter un cours", "Add a course", "Ongeza kozi", "Ongerako inyigisho");
        add("Add a video lesson", "Ajouter une leçon vidéo", "Add a video lesson", "Ongeza somo la video", "Ongerako inyigisho y'amashusho");
        add("Add a book", "Ajouter un livre", "Add a book", "Ongeza kitabu", "Ongerako igitabu");
        add("Add PDF documents", "Ajouter des documents PDF", "Add PDF documents", "Ongeza hati za PDF", "Ongerako inyandiko za PDF");
        add("Add a PDF (admin)", "Ajouter un PDF (administrateur)", "Add a PDF (admin)", "Ongeza PDF (msimamizi)", "Ongerako PDF (umuyobozi)");
        add("Add a quiz or test (admin)", "Ajouter un quiz ou un test (administrateur)", "Add a quiz or test (admin)", "Ongeza jaribio au mtihani (msimamizi)", "Ongerako ikibazo canke ikizami (umuyobozi)");
        add("+ Add", "+ Ajouter", "+ Add", "+ Ongeza", "+ Ongerako");
        add("+ Add a question", "+ Ajouter une question", "+ Add a question", "+ Ongeza swali", "+ Ongerako ikibazo");
        add("Add pictures", "Ajouter des images", "Add pictures", "Ongeza picha", "Ongerako amafoto");
        add("Add screenshots", "Ajouter des captures d'écran", "Add screenshots", "Ongeza picha za skrini", "Ongerako amafoto ya écran");
        add("Add to the library", "Ajouter à la bibliothèque", "Add to the library", "Ongeza kwenye maktaba", "Ongerako mw'isomero");
        add("Publish course", "Publier le cours", "Publish course", "Chapisha kozi", "Sohora inyigisho");
        add("Publish video", "Publier la vidéo", "Publish video", "Chapisha video", "Sohora video");
        add("Video title", "Titre de la vidéo", "Video title", "Jina la video", "Izina rya video");
        add("Caption: what will students learn?", "Description : qu'apprendront les étudiants ?", "Caption: what will students learn?", "Maelezo: wanafunzi watajifunza nini?", "Insiguro: abanyeshure bazokwiga iki?");
        add("Description: what will students learn?", "Description : qu'apprendront les étudiants ?", "Description: what will students learn?", "Maelezo: wanafunzi watajifunza nini?", "Insiguro: abanyeshure bazokwiga iki?");
        add("What is this book about?", "De quoi parle ce livre ?", "What is this book about?", "Kitabu hiki kinahusu nini?", "Iyi gitabu ivuga ivyerekeye iki?");
        add("Book title", "Titre du livre", "Book title", "Jina la kitabu", "Izina ry'igitabu");
        add("Author", "Auteur", "Author", "Mwandishi", "Uwacanditse");
        add("Access", "Accès", "Access", "Ufikiaji", "Uburenganzira bwo gushikira");
        add("Access and physical copy", "Accès et exemplaire physique", "Access and physical copy", "Ufikiaji na nakala ya karatasi", "Uburenganzira n'igitabu c'impapuro");
        add("Documents (PDF)", "Documents (PDF)", "Documents (PDF)", "Hati (PDF)", "Inyandiko (PDF)");
        add("PDF documents (optional)", "Documents PDF (facultatif)", "PDF documents (optional)", "Hati za PDF (si lazima)", "Inyandiko za PDF (si ngombwa)");
        add("PDF of the book (required)", "PDF du livre (obligatoire)", "PDF of the book (required)", "PDF ya kitabu (inahitajika)", "PDF y'igitabu (irakenewe)");
        add("Cover picture (optional)", "Image de couverture (facultatif)", "Cover picture (optional)", "Picha ya jalada (si lazima)", "Ifoto y'urupapuro rw'imbere (si ngombwa)");
        add("Pictures (1 to 5)", "Images (de 1 à 5)", "Pictures (1 to 5)", "Picha (1 hadi 5)", "Amafoto (1 gushika kuri 5)");
        add("Contact info (optional)", "Coordonnées (facultatif)", "Contact info (optional)", "Maelezo ya mawasiliano (si lazima)", "Amakuru yo kuvugana (si ngombwa)");
        add("Other (address, office hours...)", "Autres (adresse, heures d'ouverture...)", "Other (address, office hours...)", "Nyingine (anwani, saa za kazi...)", "Ibindi (aderesi, amasaha y'akazi...)");
        add("Website", "Site web", "Website", "Tovuti", "Urubuga");
        add("WhatsApp number (with country code)", "Numéro WhatsApp (avec indicatif du pays)", "WhatsApp number (with country code)", "Nambari ya WhatsApp (pamoja na msimbo wa nchi)", "Nomero ya WhatsApp (hamwe n'ikimenyetso c'igihugu)");
        add("Video (optional)", "Vidéo (facultatif)", "Video (optional)", "Video (si lazima)", "Video (si ngombwa)");
        add("Quizzes & tests", "Quiz et tests", "Quizzes & tests", "Majaribio na mitihani", "Ibibazo n'ibizami");
        add("Questions", "Questions", "Questions", "Maswali", "Ibibazo");
        add("All", "Tout", "All", "Zote", "Vyose");
        add("Like", "J'aime", "Like", "Penda", "Kunda");
        add("Comment", "Commentaire", "Comment", "Maoni", "Iciyumviro");
        add("Comments", "Commentaires", "Comments", "Maoni", "Ivyiyumviro");
        add("Ask the teacher", "Demander à l'enseignant", "Ask the teacher", "Muulize mwalimu", "Baza umwigisha");
        add("Chat with friends", "Discuter avec des amis", "Chat with friends", "Gumzo na marafiki", "Rungikiranira n'abagenzi");
        add("Maison AI", "Maison AI", "Maison AI", "Maison AI", "Maison AI");
        add("Ask Maison AI", "Demander à Maison AI", "Ask Maison AI", "Uliza Maison AI", "Baza Maison AI");
        add("Ask Maison AI...", "Demandez à Maison AI...", "Ask Maison AI...", "Uliza Maison AI...", "Baza Maison AI...");
        add("Your study helper: questions, emails, tips", "Votre assistant d'étude : questions, e-mails et conseils", "Your study helper: questions, emails, tips", "Msaidizi wako wa masomo: maswali, barua pepe na ushauri", "Umufasha wawe mu kwiga: ibibazo, imeri n'impanuro");
        add("Ask me anything about your courses, office work, writing and study tips.", "Posez-moi vos questions sur les cours, le travail de bureau, la rédaction et les conseils d'étude.", "Ask me anything about your courses, office work, writing and study tips.", "Niulize chochote kuhusu kozi, kazi za ofisini, uandishi na ushauri wa masomo.", "Mbaza ico ushaka cose ku vyerekeye inyigisho, ibikorwa vyo mu biro, kwandika n'impanuro zo kwiga.");
        add("✨  AI Studio: build a whole course", "✨  Studio IA : créer un cours complet", "✨  AI Studio: build a whole course", "✨  Studio ya AI: tengeneza kozi nzima", "✨  AI Studio: tegura inyigisho yose");
        add("Describe a topic. The AI builds the course, the quizzes and a study guide.", "Décrivez un sujet. L'IA crée le cours, les quiz et un guide d'étude.", "Describe a topic. The AI builds the course, the quizzes and a study guide.", "Eleza mada. AI itatengeneza kozi, majaribio na mwongozo wa masomo.", "Sigura icigwa. AI izotegura inyigisho, ibibazo n'igitabu c'inyigisho.");
        add("The AI is planning your course...", "L'IA prépare votre cours...", "The AI is planning your course...", "AI inaandaa kozi yako...", "AI iriko irategura inyigisho yawe...");
        add("Review the plan. Edit anything you like, then create everything.", "Vérifiez le plan. Modifiez ce que vous voulez, puis créez le tout.", "Review the plan. Edit anything you like, then create everything.", "Kagua mpango. Hariri unachotaka, kisha unda kila kitu.", "Raba umugambi. Hindura ico ushaka, hanyuma utegure vyose.");
        add("Building your course. Keep this screen open.", "Création de votre cours. Gardez cet écran ouvert.", "Building your course. Keep this screen open.", "Kozi yako inatengenezwa. Acha skrini hii wazi.", "Inyigisho yawe iriko irategurwa. Guma kuri iyi écran.");
        add("Waiting", "En attente", "Waiting", "Inasubiri", "Birarindiriwe");
        add("Something went wrong.", "Une erreur s'est produite.", "Something went wrong.", "Hitilafu imetokea.", "Habaye ikibazo.");
        add("Describe the course topic first.", "Décrivez d'abord le sujet du cours.", "Describe the course topic first.", "Eleza kwanza mada ya kozi.", "Banza usigure icigwa c'inyigisho.");
        add("Keep at least one lesson.", "Conservez au moins une leçon.", "Keep at least one lesson.", "Acha angalau somo moja.", "Sigaza nibura inyigisho imwe.");
        add("The course needs a title.", "Le cours doit avoir un titre.", "The course needs a title.", "Kozi inahitaji jina.", "Inyigisho ikeneye izina.");
        add("Learning progress", "Progression de l'apprentissage", "Learning progress", "Maendeleo ya kujifunza", "Iterambere mu kwiga");
        add("OVERALL PROGRESS", "PROGRESSION GLOBALE", "OVERALL PROGRESS", "MAENDELEO YA JUMLA", "ITERAMBERE RYOSI");
        add("Complete your profile: add your photo and details. Tap here.", "Complétez votre profil : ajoutez votre photo et vos informations. Touchez ici.", "Complete your profile: add your photo and details. Tap here.", "Kamilisha wasifu wako: ongeza picha na maelezo yako. Gusa hapa.", "Uzuza umwirondoro wawe: shiramwo ifoto n'amakuru yawe. Kanda ngaha.");
        add("Quiz of the day", "Quiz du jour", "Quiz of the day", "Jaribio la siku", "Ikibazo c'umusi");
        add("Unlock with PRO", "Débloquer avec PRO", "Unlock with PRO", "Fungua kwa PRO", "Kingura ukoresheje PRO");
        add("Unlock all PRO courses", "Débloquer tous les cours PRO", "Unlock all PRO courses", "Fungua kozi zote za PRO", "Kingura inyigisho zose za PRO");
        add("Unlock all PRO books", "Débloquer tous les livres PRO", "Unlock all PRO books", "Fungua vitabu vyote vya PRO", "Kingura ibitabu vyose vya PRO");
        add("Premium access", "Accès Premium", "Premium access", "Ufikiaji wa Premium", "Uburenganzira bwa Premium");
        add("Premium", "Premium", "Premium", "Premium", "Premium");
        add("PRO", "PRO", "PRO", "PRO", "PRO");
        add("One-time payment, no subscription", "Paiement unique, sans abonnement", "One-time payment, no subscription", "Malipo ya mara moja, hakuna usajili wa kila mwezi", "Kwishura rimwe gusa, nta kwiyandikisha kwa buri kwezi");
        add("Pay with Lumicash", "Payer avec Lumicash", "Pay with Lumicash", "Lipa kwa Lumicash", "Rihira kuri Lumicash");
        add("Enter your Lumicash number", "Entrez votre numéro Lumicash", "Enter your Lumicash number", "Weka nambari yako ya Lumicash", "Andika nomero yawe ya Lumicash");
        add("Enter the code you receive", "Entrez le code reçu", "Enter the code you receive", "Weka msimbo unaopokea", "Andika kode wakiriye");
        add("6-digit code", "Code à 6 chiffres", "6-digit code", "Msimbo wa tarakimu 6", "Kode y'imibare 6");
        add("SMS code", "Code SMS", "SMS code", "Msimbo wa SMS", "Kode ya SMS");
        add("Send code", "Envoyer le code", "Send code", "Tuma msimbo", "Rungika kode");
        add("Send code by SMS", "Envoyer le code par SMS", "Send code by SMS", "Tuma msimbo kwa SMS", "Rungika kode biciye kuri SMS");
        add("Resend code", "Renvoyer le code", "Resend code", "Tuma msimbo tena", "Rungika kode kandi");
        add("Reset your password", "Réinitialiser votre mot de passe", "Reset your password", "Weka upya nenosiri lako", "Subira ushireho ijambobanga rishasha");
        add("Reset password", "Réinitialiser le mot de passe", "Reset password", "Weka upya nenosiri", "Subira ushireho ijambobanga rishasha");
        add("New password", "Nouveau mot de passe", "New password", "Nenosiri jipya", "Ijambobanga rishasha");
        add("Forgot password?", "Mot de passe oublié ?", "Forgot password?", "Umesahau nenosiri?", "Wibagiye ijambobanga?");
        add("Use a different email", "Utiliser une autre adresse e-mail", "Use a different email", "Tumia barua pepe tofauti", "Koresha iyindi aderesi ya imeri");
        add("Enter the email you registered with and we will send you a 6-digit code.", "Saisissez l'adresse e-mail utilisée lors de l'inscription et nous vous enverrons un code à 6 chiffres.", "Enter the email you registered with and we will send you a 6-digit code.", "Weka barua pepe uliyotumia kujisajili na tutakutumia msimbo wa tarakimu 6.", "Andika imeri wakoresheje wiyandikisha, tuzokurungikira kode y'imibare 6.");
        add("My certificates", "Mes certificats", "My certificates", "Vyeti vyangu", "Impamyabushobozi zanje");
        add("No certificates yet. Complete a course at 100% to receive your official certificat de réussite.", "Aucun certificat pour le moment. Terminez un cours à 100 % pour recevoir votre certificat officiel de réussite.", "No certificates yet. Complete a course at 100% to receive your official certificate of achievement.", "Bado huna vyeti. Kamilisha kozi kwa 100% ili upokee cheti rasmi cha mafanikio.", "Nta mpamyabushobozi uraronka. Sozera inyigisho ku rugero rwa 100% kugira uronke impamyabushobozi yemewe.");
        add("Certificat de réussite", "Certificat de réussite", "Certificate of achievement", "Cheti cha mafanikio", "Impamyabushobozi y'intsinzi");
        add("No notes saved yet.\n\nWhile you read a document or watch a video, tap the 🔖 button to save the spot. You will find it here.", "Aucune note enregistrée.\n\nPendant la lecture d'un document ou d'une vidéo, touchez le bouton 🔖 pour enregistrer votre position. Vous la retrouverez ici.", "No notes saved yet.\n\nWhile you read a document or watch a video, tap the 🔖 button to save the spot. You will find it here.", "Bado hakuna maelezo yaliyohifadhiwa.\n\nUnaposoma hati au kutazama video, gusa kitufe cha 🔖 kuhifadhi ulipoishia. Utayapata hapa.", "Nta twandiko turabitswe.\n\nMu gihe uriko urasoma inyandiko canke uraba video, kanda 🔖 kugira ubike aho ugeze. Uzobisanga ngaha.");
        add("Open", "Ouvrir", "Open", "Fungua", "Fungura");
        add("No saved notes yet.\n\nWhile you read a document or watch a video, tap the 🔖 button to save the spot. You will find it here.", "Aucune note enregistrée.\n\nPendant la lecture d'un document ou d'une vidéo, touchez le bouton 🔖 pour enregistrer votre position. Vous la retrouverez ici.", "No saved notes yet.\n\nWhile you read a document or watch a video, tap the 🔖 button to save the spot. You will find it here.", "Bado hakuna maelezo yaliyohifadhiwa.\n\nUnaposoma hati au kutazama video, gusa 🔖 kuhifadhi ulipoishia. Utayapata hapa.", "Nta twandiko turabitswe.\n\nMu gihe usoma inyandiko canke uraba video, kanda 🔖 kugira ubike aho ugeze. Uzobisanga ngaha.");
        add("This note has no link.", "Cette note ne contient aucun lien.", "This note has no link.", "Dokezo hili halina kiungo.", "Aka kandiko nta link karimwo.");
        add("Delete this saved note?", "Supprimer cette note enregistrée ?", "Delete this saved note?", "Ufute dokezo hili lililohifadhiwa?", "Usibe aka kandiko kabitswe?");
        add("Your progress:", "Votre progression :", "Your progress:", "Maendeleo yako:", "Iterambere ryawe:");
        add("Completed", "Terminé", "Completed", "Imekamilika", "Vyaraheze");
        add("Not started", "Non commencé", "Not started", "Haijaanza", "Ntibiratangura");
        add("No quizzes yet. Add one — students pass them to earn their certificate.", "Aucun quiz pour le moment. Ajoutez-en un : les étudiants doivent les réussir pour obtenir leur certificat.", "No quizzes yet. Add one — students pass them to earn their certificate.", "Bado hakuna majaribio. Ongeza moja — wanafunzi wayafaulu ili wapate cheti chao.", "Nta bibazo birabaho. Ongerako kimwe — abanyeshure babitsinde kugira baronke impamyabushobozi.");
        add("No documents yet.", "Aucun document pour le moment.", "No documents yet.", "Bado hakuna hati.", "Nta nyandiko zirabaho.");
        add("Edit", "Modifier", "Edit", "Hariri", "Hindura");
        add("Question", "Question", "Question", "Swali", "Ikibazo");
        add("+ Add a question", "+ Ajouter une question", "+ Add a question", "+ Ongeza swali", "+ Ongerako ikibazo");
        add("Draft questions with AI", "Rédiger des questions avec l'IA", "Draft questions with AI", "Andaa maswali kwa AI", "Tegura ibibazo ukoresheje AI");
        add("Save quiz", "Enregistrer le quiz", "Save quiz", "Hifadhi jaribio", "Bika ikibazo");
        add("Delete this quiz", "Supprimer ce quiz", "Delete this quiz", "Futa jaribio hili", "Siba iki kibazo");
        add("Delete this quiz?", "Supprimer ce quiz ?", "Delete this quiz?", "Ufute jaribio hili?", "Usibe iki kibazo?");
        add("Answers — tap the circle of the right one", "Réponses — touchez le cercle de la bonne réponse", "Answers — tap the circle of the right one", "Majibu — gusa duara la jibu sahihi", "Inyishu — kanda ku ruziga rw'inyishu y'ukuri");
        add("Quiz saved ✓", "Quiz enregistré ✓", "Quiz saved ✓", "Jaribio limehifadhiwa ✓", "Ikibazo cabitswe ✓");
        add("Review my mistakes", "Revoir mes erreurs", "Review my mistakes", "Pitia makosa yangu", "Subira urabe amakosa yanje");
        add("Your mistakes", "Vos erreurs", "Your mistakes", "Makosa yako", "Amakosa yawe");
        add("You did not answer this question.", "Vous n'avez pas répondu à cette question.", "You did not answer this question.", "Hukujibu swali hili.", "Ntiwishuye iki kibazo.");
        add("Time is up!", "Le temps est écoulé !", "Time is up!", "Muda umeisha!", "Igihe kirangiye!");
        add("Quit", "Quitter", "Quit", "Ondoka", "Sohoka");
        add("Quit this quiz?", "Quitter ce quiz ?", "Quit this quiz?", "Uondoke kwenye jaribio hili?", "Uve muri iki kibazo?");
        add("Keep going", "Continuer", "Keep going", "Endelea", "Bandanya");
        add("Checking…", "Vérification…", "Checking…", "Inakagua…", "Biriko birasuzumwa…");
        add("Saving…", "Enregistrement…", "Saving…", "Inahifadhi…", "Biriko birabikwa…");
        add("Page", "Page", "Page", "Ukurasa", "Urupapuro");
        add("Close ✕", "Fermer ✕", "Close ✕", "Funga ✕", "Funga ✕");
        add("Pinch or double-tap to zoom", "Pincez ou touchez deux fois pour zoomer", "Pinch or double-tap to zoom", "Panua kwa vidole viwili au gusa mara mbili", "Koresha intoke zibiri canke ukande kabiri kugira wagure");
        add("This page can't be enlarged.", "Cette page ne peut pas être agrandie.", "This page can't be enlarged.", "Ukurasa huu hauwezi kukuzwa.", "Uru rupapuro ntirushobora kwagurwa.");
        add("No app found to open this document.", "Aucune application ne peut ouvrir ce document.", "No app found to open this document.", "Hakuna programu ya kufungua hati hii.", "Nta porogarama ishobora gufungura iyi nyandiko.");
        add("This video can't be played right now.", "Cette vidéo ne peut pas être lue pour le moment.", "This video can't be played right now.", "Video hii haiwezi kuchezwa kwa sasa.", "Iyi video ntishobora kwerekanwa ubu.");
        add("This Android version can't show PDFs inside the app.", "Cette version d'Android ne peut pas afficher les PDF dans l'application.", "This Android version can't show PDFs inside the app.", "Toleo hili la Android haliwezi kuonyesha PDF ndani ya programu.", "Iyi verisiyo ya Android ntishobora kwerekana PDF muri porogarama.");
        add("No app found to pick files.", "Aucune application trouvée pour sélectionner des fichiers.", "No app found to pick files.", "Hakuna programu ya kuchagua faili.", "Nta porogarama ibonetse yo guhitamwo amadosiye.");
        add("No app found to pick a video.", "Aucune application trouvée pour sélectionner une vidéo.", "No app found to pick a video.", "Hakuna programu ya kuchagua video.", "Nta porogarama ibonetse yo guhitamwo video.");
        add("No app found to pick pictures.", "Aucune application trouvée pour sélectionner des images.", "No app found to pick pictures.", "Hakuna programu ya kuchagua picha.", "Nta porogarama ibonetse yo guhitamwo amafoto.");
        add("No app found to open this.", "Aucune application ne peut ouvrir cet élément.", "No app found to open this.", "Hakuna programu ya kufungua hiki.", "Nta porogarama ishobora gufungura iki.");
        add("No app found to open this link.", "Aucune application ne peut ouvrir ce lien.", "No app found to open this link.", "Hakuna programu ya kufungua kiungo hiki.", "Nta porogarama ishobora gufungura iyi link.");
        add("Can't read this file.", "Impossible de lire ce fichier.", "Can't read this file.", "Haiwezi kusoma faili hili.", "Ntishobora gusoma iyi dosiye.");
        add("Can't read this file. Try another one.", "Impossible de lire ce fichier. Essayez-en un autre.", "Can't read this file. Try another one.", "Haiwezi kusoma faili hili. Jaribu lingine.", "Ntishobora gusoma iyi dosiye. Gerageza iyindi.");
        add("This PDF is over 50 MB.", "Ce PDF dépasse 50 Mo.", "This PDF is over 50 MB.", "PDF hii ina zaidi ya MB 50.", "Iyi PDF irengeje MB 50.");
        add("This picture is too big.", "Cette image est trop volumineuse.", "This picture is too big.", "Picha hii ni kubwa mno.", "Iyi foto irarengeje urugero.");
        add("This video is over 200 MB. Choose a smaller one or paste a link.", "Cette vidéo dépasse 200 Mo. Choisissez-en une plus petite ou collez un lien.", "This video is over 200 MB. Choose a smaller one or paste a link.", "Video hii ina zaidi ya MB 200. Chagua ndogo au weka kiungo.", "Iyi video irengeje MB 200. Hitamwo ntoyi canke ushireko link.");
        add("Only the administrator can add books.", "Seul l'administrateur peut ajouter des livres.", "Only the administrator can add books.", "Msimamizi pekee ndiye anayeweza kuongeza vitabu.", "Umuyobozi wenyene ni we ashobora kwongerako ibitabu.");
        add("Only the administrator can add videos.", "Seul l'administrateur peut ajouter des vidéos.", "Only the administrator can add videos.", "Msimamizi pekee ndiye anayeweza kuongeza video.", "Umuyobozi wenyene ni we ashobora kwongerako amavideo.");
        add("Only the administrator can add courses.", "Seul l'administrateur peut ajouter des cours.", "Only the administrator can add courses.", "Msimamizi pekee ndiye anayeweza kuongeza kozi.", "Umuyobozi wenyene ni we ashobora kwongerako inyigisho.");
        add("Choose the PDF of the book first.", "Choisissez d'abord le PDF du livre.", "Choose the PDF of the book first.", "Chagua kwanza PDF ya kitabu.", "Banza uhitemwo PDF y'igitabu.");
        add("Book added. Students can read it now.", "Livre ajouté. Les étudiants peuvent maintenant le lire.", "Book added. Students can read it now.", "Kitabu kimeongezwa. Wanafunzi wanaweza kukisoma sasa.", "Igitabu carongereweko. Abanyeshure barashobora kugisoma ubu.");
        add("Video published. Students can watch it now.", "Vidéo publiée. Les étudiants peuvent maintenant la regarder.", "Video published. Students can watch it now.", "Video imechapishwa. Wanafunzi wanaweza kuitazama sasa.", "Video yasohowe. Abanyeshure barashobora kuyiraba ubu.");
        add("Add at least one picture", "Ajoutez au moins une image", "Add at least one picture", "Ongeza angalau picha moja", "Ongerako n'imiburiburi ifoto imwe");
        add("No payments yet. Premium activations with Lumicash will appear here.", "Aucun paiement pour le moment. Les activations Premium avec Lumicash apparaîtront ici.", "No payments yet. Premium activations with Lumicash will appear here.", "Bado hakuna malipo. Uwezeshaji wa Premium kupitia Lumicash utaonekana hapa.", "Nta mahera aratanga. Gufungura Premium biciye kuri Lumicash bizogaragara ngaha.");
        add("Refresh status", "Actualiser le statut", "Refresh status", "Sasisha hali", "Subira usuzume uko vyifashe");
        add("Retry payment", "Réessayer le paiement", "Retry payment", "Jaribu malipo tena", "Subira wishure");
        add("No payment in progress", "Aucun paiement en cours", "No payment in progress", "Hakuna malipo yanayoendelea", "Nta kwishura kuriko kurakorwa");
        // ---- live classes (v3.14) ----
        add("Live classes", "Cours en direct", "Live classes", "Madarasa ya moja kwa moja", "Amasomo ya live");
        add("Admin: live classes", "Administrateur : cours en direct", "Admin: live classes", "Msimamizi: madarasa ya moja kwa moja", "Umuyobozi: amasomo ya live");
        add("+  Schedule a class", "+  Programmer un cours", "+  Schedule a class", "+  Panga darasa", "+  Tegura isomo");
        add("Schedule a class", "Programmer un cours", "Schedule a class", "Panga darasa", "Tegura isomo");
        add("Upcoming classes", "Cours à venir", "Upcoming classes", "Madarasa yajayo", "Amasomo ategerejwe");
        add("Past classes", "Cours passés", "Past classes", "Madarasa yaliyopita", "Amasomo yahise");
        add("No upcoming class right now.", "Aucun cours à venir pour le moment.", "No upcoming class right now.", "Hakuna darasa linalokuja kwa sasa.", "Nta somo riteganijwe ubu.");
        add("No live classes yet.\nTap the button below to schedule the first one.", "Aucun cours en direct pour l'instant.\nAppuyez sur le bouton ci-dessous pour programmer le premier.", "No live classes yet.\nTap the button below to schedule the first one.", "Bado hakuna madarasa ya moja kwa moja.\nBonyeza kitufe hapa chini kupanga la kwanza.", "Nta somo rya live rirateguwe.\nIkanda akabuto ko hasi utegure irya mbere.");
        add("No live classes scheduled yet.\nYou will get a notification when one is planned.", "Aucun cours en direct programmé pour l'instant.\nVous recevrez une notification dès qu'un cours sera prévu.", "No live classes scheduled yet.\nYou will get a notification when one is planned.", "Bado hakuna madarasa ya moja kwa moja yaliyopangwa.\nUtapata arifa darasa litakapopangwa.", "Nta somo rya live riraterwa.\nUzoronka itangazo igihe rizotegurwa.");
        add("Join class", "Rejoindre le cours", "Join class", "Jiunge na darasa", "Injira mw'isomo");
        add("Join (opens 15 min before)", "Rejoindre (ouvre 15 min avant)", "Join (opens 15 min before)", "Jiunge (hufunguka dakika 15 kabla)", "Injira (rifungurwa iminota 15 imbere)");
        add("Ended", "Terminé", "Ended", "Limeisha", "Ryarangiye");
        add("Live now", "En direct", "Live now", "Moja kwa moja sasa", "Riraba ubu");
        add("Next live class", "Prochain cours en direct", "Next live class", "Darasa lijalo la moja kwa moja", "Isomo rikurikira rya live");
        add("Starts in", "Commence dans", "Starts in", "Linaanza baada ya", "Ritangura mu");
        add("day", "jour", "day", "siku", "musi");
        add("days", "jours", "days", "siku", "iminsi");
        add("This class has not started yet", "Ce cours n'a pas encore commencé", "This class has not started yet", "Darasa halijaanza bado", "Isomo ntiriratangura");
        add("The link opens 15 minutes before the start. Open it anyway?", "Le lien s'ouvre 15 minutes avant le début. L'ouvrir quand même ?", "The link opens 15 minutes before the start. Open it anyway?", "Kiungo hufunguka dakika 15 kabla ya kuanza. Ukifungue hata hivyo?", "Ihuriro rifungurwa iminota 15 mbere yo gutangura. Urashaka kurifungura naho?");
        add("Open anyway", "Ouvrir quand même", "Open anyway", "Fungua hata hivyo", "Rifungure naho");
        add("Not now", "Pas maintenant", "Not now", "Si sasa", "Atari ubu");
        add("Delete this class?", "Supprimer ce cours ?", "Delete this class?", "Futa darasa hili?", "Urashaka gusiba iri somo?");
        add("Students will be told that it is cancelled.", "Les étudiants seront informés de l'annulation.", "Students will be told that it is cancelled.", "Wanafunzi wataambiwa limeghairiwa.", "Abanyeshure bazimenyeshwa ko ryahagaritswe.");
        add("No app can open this link.", "Aucune application ne peut ouvrir ce lien.", "No app can open this link.", "Hakuna programu inayoweza kufungua kiungo hiki.", "Nta porogaramu ishobora gufungura iri huriro.");
        add("Schedule a live class", "Programmer un cours en direct", "Schedule a live class", "Panga darasa la moja kwa moja", "Tegura isomo rya live");
        add("Edit live class", "Modifier le cours en direct", "Edit live class", "Hariri darasa la moja kwa moja", "Hindura isomo rya live");
        add("Create the meeting in Google Meet, then paste its link here. Students are notified and get a reminder.", "Créez la réunion dans Google Meet, puis collez son lien ici. Les étudiants sont notifiés et reçoivent un rappel.", "Create the meeting in Google Meet, then paste its link here. Students are notified and get a reminder.", "Tengeneza mkutano kwenye Google Meet, kisha bandika kiungo chake hapa. Wanafunzi wanaarifiwa na kupata kikumbusho.", "Tegura inama muri Google Meet, hanyuma ushire ihuriro ryayo hano. Abanyeshure bamenyeshwa kandi bibutswa.");
        add("Class title", "Titre du cours", "Class title", "Kichwa cha darasa", "Umutwe w'isomo");
        add("Google Meet link (https://meet.google.com/...)", "Lien Google Meet (https://meet.google.com/...)", "Google Meet link (https://meet.google.com/...)", "Kiungo cha Google Meet (https://meet.google.com/...)", "Ihuriro rya Google Meet (https://meet.google.com/...)");
        add("Date and time (your phone's time zone)", "Date et heure (fuseau horaire de votre téléphone)", "Date and time (your phone's time zone)", "Tarehe na saa (saa za simu yako)", "Itariki n'isaha (isaha y'ikoresha ryawe)");
        add("Duration in minutes (default 60)", "Durée en minutes (60 par défaut)", "Duration in minutes (default 60)", "Muda kwa dakika (kawaida 60)", "Igihe mu minota (isanzwe 60)");
        add("Course (optional): none", "Cours (facultatif) : aucun", "Course (optional): none", "Kozi (hiari): hakuna", "Inyigisho (si ngombwa): nta");
        add("Course (optional)", "Cours (facultatif)", "Course (optional)", "Kozi (hiari)", "Inyigisho (si ngombwa)");
        add("none", "aucun", "none", "hakuna", "nta");
        add("What will you teach? Passcode or notes (optional)", "Que allez-vous enseigner ? Code d'accès ou notes (facultatif)", "What will you teach? Passcode or notes (optional)", "Utafundisha nini? Nenosiri au maelezo (hiari)", "Uzokwigisha iki? Ikirango canke ibisobanuro (si ngombwa)");
        add("Schedule class", "Programmer le cours", "Schedule class", "Panga darasa", "Tegura isomo");
        add("Save changes", "Enregistrer les modifications", "Save changes", "Hifadhi mabadiliko", "Bika ivyahinduwe");
        add("Link to a course", "Lier à un cours", "Link to a course", "Unganisha na kozi", "Huza n'inyigisho");
        add("No specific course", "Aucun cours précis", "No specific course", "Hakuna kozi maalum", "Nta nyigisho yihariye");
        add("Class updated.", "Cours mis à jour.", "Class updated.", "Darasa limesasishwa.", "Isomo ryahinduwe.");
        add("Class scheduled. Students were notified.", "Cours programmé. Les étudiants ont été notifiés.", "Class scheduled. Students were notified.", "Darasa limepangwa. Wanafunzi wamearifiwa.", "Isomo ryateguwe. Abanyeshure bamenyeshejwe.");
        add("Please enter a title for the class.", "Veuillez saisir un titre pour le cours.", "Please enter a title for the class.", "Tafadhali weka kichwa cha darasa.", "Nimushire umutwe w'isomo.");
        add("Please paste a Google Meet link (meet.google.com/...).", "Veuillez coller un lien Google Meet (meet.google.com/...).", "Please paste a Google Meet link (meet.google.com/...).", "Tafadhali bandika kiungo cha Google Meet (meet.google.com/...).", "Nimushire ihuriro rya Google Meet (meet.google.com/...).");
        add("Please paste a valid Google Meet link (meet.google.com/...).", "Veuillez coller un lien Google Meet valide (meet.google.com/...).", "Please paste a valid Google Meet link (meet.google.com/...).", "Tafadhali bandika kiungo sahihi cha Google Meet (meet.google.com/...).", "Nimushire ihuriro rya Google Meet ryemewe (meet.google.com/...).");
        add("Please choose the date and time of the class.", "Veuillez choisir la date et l'heure du cours.", "Please choose the date and time of the class.", "Tafadhali chagua tarehe na saa ya darasa.", "Nimutoranye itariki n'isaha y'isomo.");
        add("The duration must be between 10 and 480 minutes.", "La durée doit être comprise entre 10 et 480 minutes.", "The duration must be between 10 and 480 minutes.", "Muda lazima uwe kati ya dakika 10 na 480.", "Igihe gikwiye kuba hagati y'iminota 10 na 480.");
        add("This time is already in the past. Please choose a future time.", "Cette heure est déjà passée. Veuillez choisir une heure future.", "This time is already in the past. Please choose a future time.", "Muda huu umeshapita. Tafadhali chagua muda ujao.", "Iyi saha yarahise. Nimutoranye isaha izoza.");
        add("This class no longer exists.", "Ce cours n'existe plus.", "This class no longer exists.", "Darasa hili halipo tena.", "Iri somo ntirikibaho.");
        add("Missing class id.", "Identifiant du cours manquant.", "Missing class id.", "Kitambulisho cha darasa hakipo.", "Nomero y'isomo ntihari.");
        add("New live class", "Nouveau cours en direct", "New live class", "Darasa jipya la moja kwa moja", "Isomo rishasha rya live");
        add("Live class rescheduled", "Cours en direct reprogrammé", "Live class rescheduled", "Darasa la moja kwa moja limepangwa upya", "Isomo rya live ryahinduriwe igihe");
        add("Live class cancelled", "Cours en direct annulé", "Live class cancelled", "Darasa la moja kwa moja limeghairiwa", "Isomo rya live ryahagaritswe");
        add("Live class", "Cours en direct", "Live class", "Darasa la moja kwa moja", "Isomo rya live");
        add("Starts in 15 minutes. Tap to join.", "Commence dans 15 minutes. Touchez pour rejoindre.", "Starts in 15 minutes. Tap to join.", "Linaanza baada ya dakika 15. Gusa ili ujiunge.", "Ritangura mu minota 15. Ikanda winjire.");
        add("Your live class is starting now. Tap to join.", "Votre cours en direct commence maintenant. Touchez pour rejoindre.", "Your live class is starting now. Tap to join.", "Darasa lako la moja kwa moja linaanza sasa. Gusa ili ujiunge.", "Isomo ryawe rya live riratangura ubu. Ikanda winjire.");
        add("Physical copy requests", "Demandes d'exemplaires physiques", "Physical copy requests", "Maombi ya nakala za karatasi", "Ibisabwa vy'ibitabu vy'impapuro");
        add("Get a physical copy", "Obtenir un exemplaire physique", "Get a physical copy", "Pata nakala ya karatasi", "Ronswa igitabu c'impapuro");
        add("Physical copy", "Exemplaire physique", "Physical copy", "Nakala ya karatasi", "Igitabu c'impapuro");
        add("Delivery address (city, street...)", "Adresse de livraison (ville, rue...)", "Delivery address (city, street...)", "Anwani ya kupeleka (jiji, mtaa...)", "Aderesi yo gushikiriza (igisagara, ibarabara...)");
        add("Note (optional)", "Note (facultatif)", "Note (optional)", "Dokezo (si lazima)", "Akantu (si ngombwa)");
        add("Requested", "Demandé", "Requested", "Imeombwa", "Vy asabwe");
        add("Request confirmed", "Demande confirmée", "Request confirmed", "Ombi limethibitishwa", "Ico wasavye cemejwe");
        add("Change state", "Modifier l'état", "Change state", "Badilisha hali", "Hindura uko vyifashe");
        add("State of this request", "État de cette demande", "State of this request", "Hali ya ombi hili", "Uko ico wasavye cifashe");
        add("Report a bug", "Signaler un problème", "Report a bug", "Ripoti hitilafu", "Menyesha ikibazo");
        add("Tell us what went wrong. Your email app will open with the report ready to send to the developers.", "Décrivez le problème. Votre application e-mail s'ouvrira avec le rapport prêt à être envoyé aux développeurs.", "Tell us what went wrong. Your email app will open with the report ready to send to the developers.", "Tuambie kilichoharibika. Programu yako ya barua pepe itafunguka na ripoti tayari kutumwa kwa watengenezaji.", "Tubwire ikibazo cabaye. Porogarama ya imeri yawe izofunguka ifise raporo iteguwe kurungikirwa abatekinisiye.");
        add("Short summary", "Bref résumé", "Short summary", "Muhtasari mfupi", "Incamake ngufi");
        add("What happened? What did you expect? Which screen were you on?", "Que s'est-il passé ? Qu'attendiez-vous ? Sur quel écran étiez-vous ?", "What happened? What did you expect? Which screen were you on?", "Nini kilitokea? Ulitarajia nini? Ulikuwa kwenye skrini gani?", "Habaye iki? Wari witeze iki? Wari uri kuri écran iyihe?");
        add("Screenshots (0/5)", "Captures d'écran (0/5)", "Screenshots (0/5)", "Picha za skrini (0/5)", "Amafoto ya écran (0/5)");
        add("Tap a screenshot to remove it.", "Touchez une capture d'écran pour la supprimer.", "Tap a screenshot to remove it.", "Gusa picha ya skrini ili kuiondoa.", "Kanda ifoto ya écran kugira uyikureho.");
        add("Send report by email", "Envoyer le rapport par e-mail", "Send report by email", "Tuma ripoti kwa barua pepe", "Rungika raporo kuri imeri");
        add("You can attach up to ", "Vous pouvez joindre jusqu'à ", "You can attach up to ", "Unaweza kuambatisha hadi ", "Urashobora gushirako gushika kuri ");
        add("No gallery app found.", "Aucune application de galerie trouvée.", "No gallery app found.", "Hakuna programu ya picha iliyopatikana.", "Nta porogarama y'amafoto ibonetse.");
        add("Please wait, adding screenshots...", "Veuillez patienter, ajout des captures d'écran...", "Please wait, adding screenshots...", "Tafadhali subiri, inaongeza picha za skrini...", "Rindira gatoyi, biriko birongerako amafoto ya écran...");
        add("No gallery app found.", "Aucune application de galerie trouvée.", "No gallery app found.", "Hakuna programu ya picha iliyopatikana.", "Nta porogarama y'amafoto ibonetse.");
        add("No messages yet.\nSay hello to ", "Aucun message pour le moment.\nDites bonjour à ", "No messages yet.\nSay hello to ", "Bado hakuna ujumbe.\nMsalimie ", "Nta butumwa burabaho.\nRamutsa ");
        add("No chats yet.\nTap \"New chat\" and type the username of a friend.", "Aucune discussion.\nTouchez \"Nouvelle discussion\" et saisissez le nom d'utilisateur d'un ami.", "No chats yet.\nTap \"New chat\" and type the username of a friend.", "Bado hakuna gumzo.\nGusa \"Gumzo jipya\" na uandike jina la mtumiaji la rafiki.", "Nta butumwa burabaho.\nKanda \"Ubutumwa bushasha\" wandike izina ry'uwugenzi ukoresha.");
        add("Your friends type this username to find you and start a chat.", "Vos amis saisissent ce nom d'utilisateur pour vous trouver et démarrer une discussion.", "Your friends type this username to find you and start a chat.", "Marafiki wako wataandika jina hili la mtumiaji ili wakupate na kuanza gumzo.", "Abagenzi bawe bandika iri zina kugira bakuronke batangure ubutumwa.");
        add("Change your username", "Modifier votre nom d'utilisateur", "Change your username", "Badilisha jina lako la mtumiaji", "Hindura izina ukoresha");
        add("Your old chats stay as they are. Tell your friends your new username", "Vos anciennes discussions restent inchangées. Informez vos amis de votre nouveau nom d'utilisateur.", "Your old chats stay as they are. Tell your friends your new username", "Mazungumzo yako ya zamani yatabaki. Waambie marafiki jina lako jipya la mtumiaji.", "Ubutumwa bwa kera buzoguma uko buri. Bwira abagenzi bawe izina rishasha ukoresha.");
        add("Type the username of the friend you want to chat with.", "Saisissez le nom d'utilisateur de l'ami avec qui vous voulez discuter.", "Type the username of the friend you want to chat with.", "Andika jina la mtumiaji la rafiki unayetaka kuzungumza naye.", "Andika izina ry'uwugenzi ushaka kurungikira ubutumwa.");
        add("Please type your friend's username.", "Veuillez saisir le nom d'utilisateur de votre ami.", "Please type your friend's username.", "Tafadhali andika jina la mtumiaji la rafiki yako.", "Andika izina ry'uwugenzi ukoresha.");
        add("That is your own username. Type a friend's username.", "C'est votre propre nom d'utilisateur. Saisissez celui d'un ami.", "That is your own username. Type a friend's username.", "Hilo ni jina lako la mtumiaji. Andika jina la rafiki.", "Iryo ni izina ryawe ukoresha. Andika iry'uwugenzi.");
        add("Unexpected reply from the server.", "Réponse inattendue du serveur.", "Unexpected reply from the server.", "Jibu lisilotarajiwa kutoka kwenye seva.", "Inyishu itari yitezwe iva kuri server.");
        add("Seen", "Vu", "Seen", "Imeonekana", "Vyabonetse");
        add("Not sent. Tap the arrow to try again.", "Non envoyé. Touchez la flèche pour réessayer.", "Not sent. Tap the arrow to try again.", "Haijatumwa. Gusa mshale ili ujaribu tena.", "Ntikirungitswe. Kanda akambi kugira ugerageze kandi.");
        add("Loading photo...", "Chargement de la photo...", "Loading photo...", "Inapakia picha...", "Biriko birafungura ifoto...");
        add("Can't load this photo.", "Impossible de charger cette photo.", "Can't load this photo.", "Haiwezi kupakia picha hii.", "Ntishobora gufungura iyi foto.");
        add("Sending photo", "Envoi de la photo", "Sending photo", "Inatuma picha", "Biriko birarungika ifoto");
        add("Allow the microphone to send voice messages.", "Autorisez le microphone pour envoyer des messages vocaux.", "Allow the microphone to send voice messages.", "Ruhusu maikrofoni kutuma ujumbe wa sauti.", "Emera microphone kugira urungike ubutumwa bw'ijwi.");
        add("Maximum length reached: sending your voice message.", "Durée maximale atteinte : envoi de votre message vocal.", "Maximum length reached: sending your voice message.", "Muda wa juu umefikiwa: inatuma ujumbe wako wa sauti.", "Igihe ntarengwa kirangiye: biriko birarungika ubutumwa bw'ijwi.");
        add("Can't start the microphone. Is another app using it?", "Impossible de démarrer le microphone. Une autre application l'utilise-t-elle ?", "Can't start the microphone. Is another app using it?", "Haiwezi kuwasha maikrofoni. Programu nyingine inaitumia?", "Ntishobora gutangura microphone. Hari iyindi porogarama iyikoresha?");
        add("Too short. Tap the microphone, speak, then tap send.", "Trop court. Touchez le microphone, parlez, puis touchez envoyer.", "Too short. Tap the microphone, speak, then tap send.", "Ni fupi mno. Gusa maikrofoni, zungumza, kisha gusa tuma.", "Ni bigufi cane. Kanda microphone, uvuge, hanyuma ukande kurungika.");
        add("Can't play this voice message.", "Impossible de lire ce message vocal.", "Can't play this voice message.", "Haiwezi kucheza ujumbe huu wa sauti.", "Ntishobora kwumviriza ubu butumwa bw'ijwi.");
        add("No internet connection. Connect once to save this lesson.", "Aucune connexion Internet. Connectez-vous une fois pour enregistrer cette leçon.", "No internet connection. Connect once to save this lesson.", "Hakuna intaneti. Unganisha mara moja ili kuhifadhi somo hili.", "Nta internet. Huza rimwe kugira ubike iri somo.");
        add("Offline downloads are a Premium feature.", "Les téléchargements hors ligne sont réservés à Premium.", "Offline downloads are a Premium feature.", "Upakuaji wa nje ya mtandao ni huduma ya Premium.", "Gukurira udakoresheje internet ni igikorwa ca Premium.");
        add("This lesson is a web link, so it can't be saved on the phone.", "Cette leçon est un lien web et ne peut donc pas être enregistrée sur le téléphone.", "This lesson is a web link, so it can't be saved on the phone.", "Somo hili ni kiungo cha wavuti, kwa hiyo haliwezi kuhifadhiwa kwenye simu.", "Iri somo ni link yo kuri internet, ntirishobora kubikwa muri telefone.");
        add("Download cancelled.", "Téléchargement annulé.", "Download cancelled.", "Upakuaji umeghairiwa.", "Gukurura vyahagaritswe.");
        add("Removed from this phone.", "Supprimé de ce téléphone.", "Removed from this phone.", "Imeondolewa kwenye simu hii.", "Vyakuwe kuri iyi telefone.");
        add("Not enough storage", "Espace de stockage insuffisant", "Not enough storage", "Nafasi ya kuhifadhi haitoshi", "Ububiko ntibukwiye");
        add("You are on mobile data", "Vous utilisez les données mobiles", "You are on mobile data", "Unatumia data ya simu", "Uriko ukoresha internet ya telefone");
        add("Not now", "Pas maintenant", "Not now", "Sio sasa", "Si ubu");
        add("Download now", "Télécharger maintenant", "Download now", "Pakua sasa", "Kurura ubu");
        add("No saved notes yet.", "Aucune note enregistrée pour le moment.", "No saved notes yet.", "Bado hakuna maelezo yaliyohifadhiwa.", "Nta twandiko turabitswe kugeza ubu.");
        add("Comments (", "Commentaires (", "Comments (", "Maoni (", "Ivyiyumviro (");
        add("Nothing saved yet.\n\nOpen a video lesson or a course document and tap \"Save offline\" to watch or read it later without internet.", "Rien n'est encore enregistré.\n\nOuvrez une leçon vidéo ou un document de cours et touchez \"Enregistrer hors ligne\" pour le regarder ou le lire plus tard sans Internet.", "Nothing saved yet.\n\nOpen a video lesson or a course document and tap \"Save offline\" to watch or read it later without internet.", "Bado hakuna kilichohifadhiwa.\n\nFungua somo la video au hati ya kozi kisha gusa \"Hifadhi nje ya mtandao\" ili kuitazama au kuisoma baadaye bila intaneti.", "Nta kintu kirabikwa.\n\nFungura inyigisho y'amashusho canke inyandiko y'inyigisho ukande \"Bika udakoresheje internet\" kugira uvyihwe canke uvyisome hanyuma.");
        add("Your Premium has ended. Your saved lessons are kept on this phone; renew Premium to use them again. Tap here to renew.", "Votre accès Premium a expiré. Vos leçons enregistrées restent sur ce téléphone ; renouvelez Premium pour les utiliser à nouveau. Touchez ici pour renouveler.", "Your Premium has ended. Your saved lessons are kept on this phone; renew Premium to use them again. Tap here to renew.", "Muda wako wa Premium umeisha. Masomo uliyohifadhi yako kwenye simu hii; fanya upya Premium ili uyatumie tena. Gusa hapa kufanya upya.", "Igihe ca Premium caheze. Inyigisho wabitse ziracari muri telefone; wongere Premium kugira uzikoreshe. Kanda ngaha kugira wongere.");
        add("Complete a lesson (+10%)", "Terminer une leçon (+10 %)", "Complete a lesson (+10%)", "Kamilisha somo (+10%)", "Sozera inyigisho (+10%)");
        add("Students see it as soon as you publish.", "Les étudiants le verront dès sa publication.", "Students see it as soon as you publish.", "Wanafunzi wataiona mara tu utakapoichapisha.", "Abanyeshure bazoyibona ukimara kuyisohora.");
        add("Students see it in My courses as soon as you publish.", "Les étudiants le verront dans Mes cours dès sa publication.", "Students see it in My courses as soon as you publish.", "Wanafunzi wataiona kwenye Kozi zangu mara tu utakapoichapisha.", "Abanyeshure bazoyibona mu Nyigisho zanje ukimara kuyisohora.");
        add("Students read it as a PDF in the Library.", "Les étudiants le lisent en PDF dans la bibliothèque.", "Students read it as a PDF in the Library.", "Wanafunzi watakisoma kama PDF kwenye Maktaba.", "Abanyeshure bazoyisoma nka PDF mw'Isomero.");
        add("Course details, a brochure, a schedule... Up to 5 PDFs, 20 MB each. Students read them inside the app.", "Détails du cours, brochure, programme... Jusqu'à 5 PDF de 20 Mo chacun. Les étudiants les consultent dans l'application.", "Course details, a brochure, a schedule... Up to 5 PDFs, 20 MB each. Students read them inside the app.", "Maelezo ya kozi, brosha, ratiba... Hadi PDF 5, kila moja MB 20. Wanafunzi watazisoma ndani ya programu.", "Amakuru y'inyigisho, agatabu, urutonde... PDF gushika kuri 5, imwe imwe MB 20. Abanyeshure bazobisoma muri porogarama.");
        add("PRO activates once the payment is confirmed.", "PRO sera activé dès confirmation du paiement.", "PRO activates once the payment is confirmed.", "PRO itawashwa mara tu malipo yatakapothibitishwa.", "PRO izokora amafaranga amaze kwemezwa.");
        add("PRO course (only premium accounts can open it)", "Cours PRO (seuls les comptes Premium peuvent l'ouvrir)", "PRO course (only premium accounts can open it)", "Kozi ya PRO (akaunti za Premium pekee zinaweza kuifungua)", "Inyigisho ya PRO (konti za Premium gusa ni zo zishobora kuyifungura)");
        add("PRO book (only premium accounts can read it)", "Livre PRO (seuls les comptes Premium peuvent le lire)", "PRO book (only premium accounts can read it)", "Kitabu cha PRO (akaunti za Premium pekee zinaweza kukisoma)", "Igitabu ca PRO (konti za Premium gusa ni zo zishobora kugisoma)");
        add("PRO PDFs (the PDFs added here are paid)", "PDF PRO (les PDF ajoutés ici sont payants)", "PRO PDFs (the PDFs added here are paid)", "PDF za PRO (PDF zinazoongezwa hapa zinalipiwa)", "PDF za PRO (PDF zongerwako ngaha zirarihirwa)");
        add("Students can ask for a physical copy", "Les étudiants peuvent demander un exemplaire physique", "Students can ask for a physical copy", "Wanafunzi wanaweza kuomba nakala ya karatasi", "Abanyeshure barashobora gusaba igitabu c'impapuro");
        add("Price of the physical copy (optional)", "Prix de l'exemplaire physique (facultatif)", "Price of the physical copy (optional)", "Bei ya nakala ya karatasi (si lazima)", "Igiciro c'igitabu c'impapuro (si ngombwa)");
        add("Complete your profile: add your photo and details. Tap here.", "Complétez votre profil : ajoutez votre photo et vos informations. Touchez ici.", "Complete your profile: add your photo and details. Tap here.", "Kamilisha wasifu wako: ongeza picha na maelezo. Gusa hapa.", "Uzuza umwirondoro wawe: shiramwo ifoto n'amakuru. Kanda ngaha.");
        add("Swipe to see more pictures. Tap one to enlarge.", "Faites glisser pour voir d'autres images. Touchez-en une pour l'agrandir.", "Swipe to see more pictures. Tap one to enlarge.", "Telezesha kuona picha zaidi. Gusa picha ili kuikuza.", "Sunikira kugira ubone ayandi mafoto. Kanda imwe kugira uyagure.");
        add("Try again", "Réessayer", "Try again", "Jaribu tena", "Subira ugerageze");
        add("Contact", "Contact", "Contact", "Mawasiliano", "Aho bovuganira");
        add("Had an issue? Contact us at\nmaisonmk@maisonmk.online", "Un avez un problème ? Contactez-nous à\nmaisonmk@maisonmk.online", "Had an issue? Contact us at\nmaisonmk@maisonmk.online", "Una tatizo? Wasiliana nasi kupitia\nmaisonmk@maisonmk.online", "Ufise ikibazo? Twandikire kuri\nmaisonmk@maisonmk.online");
        add("Admin: add a course", "Administrateur : ajouter un cours", "Admin: add a course", "Msimamizi: ongeza kozi", "Umuyobozi: ongerako inyigisho");
        add("Admin: add a video", "Administrateur : ajouter une vidéo", "Admin: add a video", "Msimamizi: ongeza video", "Umuyobozi: ongerako video");
        add("Admin: premium price", "Administrateur : prix Premium", "Admin: premium price", "Msimamizi: bei ya Premium", "Umuyobozi: igiciro ca Premium");
        add("Admin: activate premium for a student", "Administrateur : activer Premium pour un étudiant", "Admin: activate premium for a student", "Msimamizi: washa Premium kwa mwanafunzi", "Umuyobozi: fungurira umunyeshure Premium");
        add("Admin: physical copy requests", "Administrateur : demandes d'exemplaires physiques", "Admin: physical copy requests", "Msimamizi: maombi ya nakala za karatasi", "Umuyobozi: ibisabwa vy'ibitabu vy'impapuro");
        add("ADMIN", "ADMINISTRATEUR", "ADMIN", "MSIMAMIZI", "UMUYOBOZI");
        add("TEACHER", "ENSEIGNANT", "TEACHER", "MWALIMU", "UMWIGISHA");
        add("Replying to", "Réponse à", "Replying to", "Unajibu", "Wishura");
        add("Your question goes to the teacher", "Votre question est envoyée à l'enseignant", "Your question goes to the teacher", "Swali lako linatumwa kwa mwalimu", "Ikibazo cawe kirungikirwa umwigisha");
        add("Delete this message for everyone?", "Supprimer ce message pour tout le monde ?", "Delete this message for everyone?", "Ufute ujumbe huu kwa kila mtu?", "Usibe ubu butumwa kuri bose?");
        add("Delete this message and the replies under it?", "Supprimer ce message et toutes ses réponses ?", "Delete this message and the replies under it?", "Ufute ujumbe huu na majibu yake yote?", "Usibe ubu butumwa n'inyishu zabwo zose?");
        add("Delete course?", "Supprimer le cours ?", "Delete course?", "Ufute kozi?", "Usibe inyigisho?");
        add("Delete video?", "Supprimer la vidéo ?", "Delete video?", "Ufute video?", "Usibe video?");
        add("Delete book?", "Supprimer le livre ?", "Delete book?", "Ufute kitabu?", "Usibe igitabu?");
        add("The questions and every student's results for this quiz will be removed.", "Les questions et les résultats de tous les étudiants pour ce quiz seront supprimés.", "The questions and every student's results for this quiz will be removed.", "Maswali na matokeo ya kila mwanafunzi kwa jaribio hili yatafutwa.", "Ibibazo n'ibisubizo vy'abanyeshure bose kuri iki kibazo bizosibwa.");
        add("Premium price", "Prix Premium", "Premium price", "Bei ya Premium", "Igiciro ca Premium");
        add("Premium subscription", "Abonnement Premium", "Premium subscription", "Usajili wa Premium", "Kwiyandikisha muri Premium");
        add("Enter the email of the account.", "Saisissez l'adresse e-mail du compte.", "Enter the email of the account.", "Weka barua pepe ya akaunti.", "Andika imeri ya konti.");
        add("Enter the price first.", "Saisissez d'abord le prix.", "Enter the price first.", "Weka bei kwanza.", "Banza wandike igiciro.");
        add("Enter the email first.", "Saisissez d'abord l'adresse e-mail.", "Enter the email first.", "Weka barua pepe kwanza.", "Banza wandike imeri.");
        add("Activate", "Activer", "Activate", "Washa", "Koresha");
        add("Delete this saved note?", "Supprimer cette note enregistrée ?", "Delete this saved note?", "Ufute dokezo hili lililohifadhiwa?", "Usibe aka kandiko kabitswe?");
        add("Physical copy", "Exemplaire physique", "Physical copy", "Nakala ya karatasi", "Igitabu c'impapuro");
        add("We will contact you to confirm the order.", "Nous vous contacterons pour confirmer la commande.", "We will contact you to confirm the order.", "Tutawasiliana nawe kuthibitisha agizo.", "Tuzokuvugisha kugira twemeze ivyo watumije.");
        add("Send request", "Envoyer la demande", "Send request", "Tuma ombi", "Rungika ivyo usavye");
        add("Delete this screenshot?", "Supprimer cette capture d'écran ?", "Delete this screenshot?", "Ufute picha hii ya skrini?", "Usibe iyi foto ya écran?");
        add("Remove every saved lesson from this phone?", "Supprimer toutes les leçons enregistrées de ce téléphone ?", "Remove every saved lesson from this phone?", "Uondoe masomo yote yaliyohifadhiwa kwenye simu hii?", "Kuraho inyigisho zose zabitswe muri iyi telefone?");
        add("Remove every saved lesson from this phone?", "Supprimer toutes les leçons enregistrées de ce téléphone ?", "Remove every saved lesson from this phone?", "Uondoe masomo yote yaliyohifadhiwa kwenye simu hii?", "Kuraho inyigisho zose zabitswe muri iyi telefone?");
        add("No results for", "Aucun résultat pour", "No results for", "Hakuna matokeo ya", "Nta vyabonetse kuri");
        add("Search failed", "Échec de la recherche", "Search failed", "Utafutaji umeshindikana", "Kurondera vyanse");
        add("Could not open item", "Impossible d'ouvrir cet élément", "Could not open item", "Haikuweza kufungua kipengee", "Ntivyashobotse gufungura ikintu");
        add("Session expired. Please log in again.", "Votre session a expiré. Veuillez vous reconnecter.", "Session expired. Please log in again.", "Muda wa akaunti umeisha. Tafadhali ingia tena.", "Igihe ca session caheze. Subira winjire.");
        add("Code sent again", "Code renvoyé", "Code sent again", "Msimbo umetumwa tena", "Kode yasubiye kurungikwa");
        add("Password changed. Please log in.", "Mot de passe modifié. Veuillez vous connecter.", "Password changed. Please log in.", "Nenosiri limebadilishwa. Tafadhali ingia.", "Ijambobanga ryahinduwe. Subira winjire.");
        add("No app to open image", "Aucune application pour ouvrir l'image", "No app to open image", "Hakuna programu ya kufungua picha", "Nta porogarama yo gufungura ifoto");
        add("Preparing…", "Préparation…", "Preparing…", "Inaandaa…", "Biriko birategurwa…");
        add("This Android version can't show PDFs inside the app. ", "Cette version d'Android ne peut pas afficher les PDF dans l'application. ", "This Android version can't show PDFs inside the app. ", "Toleo hili la Android haliwezi kuonyesha PDF ndani ya programu. ", "Iyi verisiyo ya Android ntishobora kwerekana PDF muri porogarama. ");
        add("No app found to open this document.", "Aucune application ne peut ouvrir ce document.", "No app found to open this document.", "Hakuna programu ya kufungua hati hii.", "Nta porogarama ishobora gufungura iyi nyandiko.");
        add("No app found to open this link.", "Aucune application ne peut ouvrir ce lien.", "No app found to open this link.", "Hakuna programu ya kufungua kiungo hiki.", "Nta porogarama ishobora gufungura iyi link.");
        add("Could not take the photo. Try again.", "Impossible de prendre la photo. Réessayez.", "Could not take the photo. Try again.", "Haikuweza kupiga picha. Jaribu tena.", "Ntivyashobotse gufata ifoto. Subira ugerageze.");
        add("Could not open the photo. Try again.", "Impossible d'ouvrir la photo. Réessayez.", "Could not open the photo. Try again.", "Haikuweza kufungua picha. Jaribu tena.", "Ntivyashobotse gufungura ifoto. Subira ugerageze.");
        add("Allow the camera to take photos.", "Autorisez l'appareil photo à prendre des photos.", "Allow the camera to take photos.", "Ruhusu kamera kupiga picha.", "Emera kamera gufata amafoto.");
        add("Can't start the camera.", "Impossible de démarrer l'appareil photo.", "Can't start the camera.", "Haiwezi kuwasha kamera.", "Ntishobora gufungura kamera.");
        add("No front camera on this phone.", "Ce téléphone n'a pas de caméra frontale.", "No front camera on this phone.", "Simu hii haina kamera ya mbele.", "Iyi telefone nta kamera y'imbere ifise.");
        add("Photo updated", "Photo mise à jour", "Photo updated", "Picha imesasishwa", "Ifoto yahinduwe");
        add("Contact developer:", "Contacter le développeur :", "Contact developer:", "Wasiliana na mtengenezaji:", "Vugana n'uwutegura porogarama:");
        add("+ New chat", "+ Nouvelle discussion", "+ New chat", "+ Gumzo jipya", "+ Ubutumwa bushasha");
        add("Confirm", "Confirmer", "Confirm", "Thibitisha", "Emeza");
        add("Fill only what you want students to see.", "Ne remplissez que les informations que vous souhaitez montrer aux étudiants.", "Fill only what you want students to see.", "Jaza tu maelezo unayotaka wanafunzi wayaone.", "Uzuza gusa ivyo ushaka ko abanyeshure babona.");
        add("I already paid — check my account", "J'ai déjà payé — vérifier mon compte", "I already paid — check my account", "Tayari nimelipa — kagua akaunti yangu", "Naramaze kuriha — raba konti yanje");
        add("PAYMENT STATUS", "ÉTAT DU PAIEMENT", "PAYMENT STATUS", "HALI YA MALIPO", "UKO KURIHA VYIFASHE");
        add("Pay 150,000 BIF", "Payer 150 000 BIF", "Pay 150,000 BIF", "Lipa BIF 150,000", "Riha BIF 150.000");
        add("Save username", "Enregistrer le nom d'utilisateur", "Save username", "Hifadhi jina la mtumiaji", "Bika izina ukoresha");
        add("or paste a direct link to an MP4 video", "ou collez un lien direct vers une vidéo MP4", "or paste a direct link to an MP4 video", "au weka kiungo cha moja kwa moja cha video ya MP4", "canke ushireko link itaziguye kuri video ya MP4");
        add("or paste a link (MP4, YouTube, Vimeo...)", "ou collez un lien (MP4, YouTube, Vimeo...)", "or paste a link (MP4, YouTube, Vimeo...)", "au weka kiungo (MP4, YouTube, Vimeo...)", "canke ushireko link (MP4, YouTube, Vimeo...)");
        add("‹ Back to login", "‹ Retour à la connexion", "‹ Back to login", "‹ Rudi kwenye kuingia", "‹ Subira ku kwinjira");
        add("Nothing saved yet.\n\nOpen a video lesson or a course document and tap \"Save offline\" to watch or read it later without internet.", "Rien n'est encore enregistré.\n\nOuvrez une leçon vidéo ou un document de cours et touchez \"Enregistrer hors ligne\" pour le regarder ou le lire plus tard sans Internet.", "Nothing saved yet.\n\nOpen a video lesson or a course document and tap \"Save offline\" to watch or read it later without internet.", "Bado hakuna kilichohifadhiwa.\n\nFungua somo la video au hati ya kozi na uguse \"Hifadhi nje ya mtandao\" ili kuitazama au kuisoma baadaye bila intaneti.", "Nta kintu kirabitswe.\n\nFungura inyigisho y'amashusho canke inyandiko y'inyigisho ukande \"Bika udakoresheje internet\" kugira uvyihwe canke uvyisome hanyuma.");
        add("Allow access to your photos to pick them here. You can still take a picture or choose from Files.", "Autorisez l'accès à vos photos pour les sélectionner ici. Vous pouvez aussi prendre une photo ou choisir dans les fichiers.", "Allow access to your photos to pick them here. You can still take a picture or choose from Files.", "Ruhusu ufikiaji wa picha zako ili uzichague hapa. Bado unaweza kupiga picha au kuchagua kwenye Faili.", "Emera gushikira amafoto yawe kugira uyatoranye ngaha. Urashobora kandi gufata ifoto canke guhitamwo mu madosiye.");
        add("No description for this video.", "Aucune description pour cette vidéo.", "No description for this video.", "Hakuna maelezo ya video hii.", "Nta nsiguro y'iyi video.");
        add("Certificate ready — open My certificates", "Certificat prêt — ouvrez Mes certificats", "Certificate ready — open My certificates", "Cheti kiko tayari — fungua Vyeti vyangu", "Impamyabushobozi irateguwe — fungura Impamyabushobozi zanje");
        add("Choose a video or paste a link.", "Choisissez une vidéo ou collez un lien.", "Choose a video or paste a link.", "Chagua video au weka kiungo.", "Hitamwo video canke ushireko link.");
        add("Code sent to your phone", "Code envoyé sur votre téléphone", "Code sent to your phone", "Msimbo umetumwa kwenye simu yako", "Kode yarungitswe kuri telefone yawe");
        add("Enter the SMS code", "Saisissez le code SMS", "Enter the SMS code", "Weka msimbo wa SMS", "Andika kode ya SMS");
        add("No email app found on this phone. Please write to ", "Aucune application e-mail trouvée sur ce téléphone. Veuillez écrire à ", "No email app found on this phone. Please write to ", "Hakuna programu ya barua pepe kwenye simu hii. Tafadhali andika kwa ", "Nta porogarama ya imeri iri kuri iyi telefone. Andikira kuri ");
        add("No file app found.", "Aucune application de fichiers trouvée.", "No file app found.", "Hakuna programu ya faili iliyopatikana.", "Nta porogarama y'amadosiye ibonetse.");
        add("OK", "OK", "OK", "Sawa", "Ni sawa");
        add("Open the video and every document of this course first", "Ouvrez d'abord la vidéo et tous les documents de ce cours", "Open the video and every document of this course first", "Fungua kwanza video na hati zote za kozi hii", "Banza ufungure video n'inyandiko zose z'iyi nyigisho");
        add("Pass all the quizzes and the final test first", "Réussissez d'abord tous les quiz et le test final", "Pass all the quizzes and the final test first", "Faulu kwanza majaribio yote na mtihani wa mwisho", "Banza utsinde ibibazo vyose n'ikizami ca nyuma");
        add("Pass the lesson quizzes to unlock the final test", "Réussissez les quiz des leçons pour débloquer le test final", "Pass the lesson quizzes to unlock the final test", "Faulu majaribio ya masomo ili kufungua mtihani wa mwisho", "Tsinda ibibazo vy'inyigisho kugira ufungure ikizami ca nyuma");
        add("Please wait, the AI is still building your course.", "Veuillez patienter, l'IA prépare encore votre cours.", "Please wait, the AI is still building your course.", "Tafadhali subiri, AI bado inatengeneza kozi yako.", "Rindira gatoyi, AI iracategura inyigisho yawe.");
        add("Please write a message first.", "Veuillez d'abord écrire un message.", "Please write a message first.", "Tafadhali andika ujumbe kwanza.", "Banza wandike ubutumwa.");
        add("Recording", "Enregistrement", "Recording", "Inarekodi", "Biriko birafata ijwi");
        add("Recording   0:00", "Enregistrement   0:00", "Recording   0:00", "Inarekodi   0:00", "Biriko birafata ijwi   0:00");
        add("Draft with AI", "Rédiger avec l'IA", "Draft with AI", "Andaa kwa AI", "Tegura ukoresheje AI");
        add("No description for this video.", "Aucune description pour cette vidéo.", "No description for this video.", "Hakuna maelezo ya video hii.", "Nta nsiguro y'iyi video.");
        add("Request a code first", "Demandez d'abord un code", "Request a code first", "Omba msimbo kwanza", "Banza usabe kode");
        add("Start", "Démarrer", "Start", "Anza", "Tangura");
        add("The course will not be published.", "Le cours ne sera pas publié.", "The course will not be published.", "Kozi haitachapishwa.", "Inyigisho ntizosohorwa.");
        add("The video will not be published.", "La vidéo ne sera pas publiée.", "The video will not be published.", "Video haitachapishwa.", "Video ntizosohorwa.");
        add("This lesson needs about ", "Cette leçon nécessite environ ", "This lesson needs about ", "Somo hili linahitaji takriban ", "Iri somo rikenera nka ");
        add("Write them", "Les rédiger", "Write them", "Yaandike", "Vyandike");
        add("You can try this again in ", "Vous pourrez réessayer dans ", "You can try this again in ", "Unaweza kujaribu tena baada ya ", "Ushobora gusubira kugerageza mu ");
        add("Your friends type this username to find you and start a chat. ", "Vos amis saisissent ce nom d'utilisateur pour vous trouver et démarrer une discussion. ", "Your friends type this username to find you and start a chat. ", "Marafiki wako wataandika jina hili ili wakupate na kuanza gumzo. ", "Abagenzi bawe bandika iri zina kugira bakuronke batangure ubutumwa. ");
        add("Your old chats stay as they are. Tell your friends your new username ", "Vos anciennes discussions restent inchangées. Informez vos amis de votre nouveau nom d'utilisateur ", "Your old chats stay as they are. Tell your friends your new username ", "Mazungumzo yako ya zamani yatabaki. Waambie marafiki jina lako jipya ", "Ubutumwa bwa kera buzoguma uko buri. Bwira abagenzi bawe izina rishasha ");
        add("Your phone number", "Votre numéro de téléphone", "Your phone number", "Nambari yako ya simu", "Nomero ya telefone yawe");
        add("Your question goes to the teacher   ✕ cancel", "Votre question est envoyée à l'enseignant   ✕ annuler", "Your question goes to the teacher   ✕ cancel", "Swali lako linatumwa kwa mwalimu   ✕ ghairi", "Ikibazo cawe kirungikirwa umwigisha   ✕ rekeraho");
        add("Your username:  @", "Votre nom d'utilisateur :  @", "Your username:  @", "Jina lako la mtumiaji:  @", "Izina ukoresha:  @");
        add("✕ Quit", "✕ Quitter", "✕ Quit", "✕ Ondoka", "✕ Sohoka");
        add("✨ AI Studio", "✨ Studio IA", "✨ AI Studio", "✨ Studio ya AI", "✨ AI Studio");
        add("✨ Draft questions with AI", "✨ Rédiger des questions avec l'IA", "✨ Draft questions with AI", "✨ Andaa maswali kwa AI", "✨ Tegura ibibazo ukoresheje AI");
        add("✨ Writing questions…", "✨ Rédaction des questions…", "✨ Writing questions…", "✨ Inaandika maswali…", "✨ Biriko birandika ibibazo…");
        add("🔔  Daily study reminder: ", "🔔  Rappel d'étude quotidien : ", "🔔  Daily study reminder: ", "🔔  Kikumbusho cha masomo ya kila siku: ", "🔔  Icibutsa c'inyigisho ca buri musi: ");
        add("Remove \"", "Retirer \"", "Remove \"", "Ondoa \"", "Kuraho \" ");
        add("Saving \"", "Enregistrement de \"", "Saving \"", "Inahifadhi \"", "Biriko birabika \" ");
        add("Back to page ", "Retour à la page ", "Back to page ", "Rudi kwenye ukurasa ", "Subira ku rupapuro ");
        add("Send ", "Envoyer ", "Send ", "Tuma ", "Rungika ");
        add("Add at least one picture (up to ", "Ajoutez au moins une image (jusqu'à ", "Add at least one picture (up to ", "Ongeza angalau picha moja (hadi ", "Ongerako n'imiburiburi ifoto imwe (gushika kuri ");
        add("A course can have up to ", "Un cours peut contenir jusqu'à ", "A course can have up to ", "Kozi inaweza kuwa na hadi ", "Inyigisho ishobora kugira gushika kuri ");
        add("No email app found on this phone.", "Aucune application e-mail trouvée sur ce téléphone.", "No email app found on this phone.", "Hakuna programu ya barua pepe kwenye simu hii.", "Nta porogarama ya imeri iri kuri iyi telefone.");
        add("No app found to pick files.", "Aucune application trouvée pour sélectionner des fichiers.", "No app found to pick files.", "Hakuna programu ya kuchagua faili.", "Nta porogarama ibonetse yo guhitamwo amadosiye.");
        add("Can't read this picture.", "Impossible de lire cette image.", "Can't read this picture.", "Haiwezi kusoma picha hii.", "Ntishobora gusoma iyi foto.");
        add("No file app found.", "Aucune application de fichiers trouvée.", "No file app found.", "Hakuna programu ya faili iliyopatikana.", "Nta porogarama y'amadosiye ibonetse.");
        add("Your progress: ", "Votre progression : ", "Your progress: ", "Maendeleo yako: ", "Iterambere ryawe: ");
        add("Contact developer: ", "Contacter le développeur : ", "Contact developer: ", "Wasiliana na mtengenezaji: ", "Vugana n'uwutegura porogarama: ");
        add("⏰  Remind me at ", "⏰  Me rappeler à ", "⏰  Remind me at ", "⏰  Nikumbushe saa ", "⏰  Unyibutse isaha ya ");
        add("Ask before downloading on mobile data: ", "Demander avant de télécharger avec les données mobiles : ", "Ask before downloading on mobile data: ", "Uliza kabla ya kupakua kwa data ya simu: ", "Banza ubaze imbere yo gukura ukoresheje internet ya telefone: ");
        add("version", "version", "version", "toleo", "verisiyo");
        add("New", "Nouveau", "New", "Mpya", "Gishasha");
        add("Confirmed", "Confirmé", "Confirmed", "Imethibitishwa", "Vyemejwe");
        add("Delivered", "Livré", "Delivered", "Imefikishwa", "Vyashikirijwe");
        add("Cancelled", "Annulé", "Cancelled", "Imeghairiwa", "Vyahagaritswe");
        add("Recent photos (", "Photos récentes (", "Recent photos (", "Picha za hivi karibuni (", "Amafoto aheruka (");
        add("Downloading... ", "Téléchargement... ", "Downloading... ", "Inapakua... ", "Biriko biravanywa... ");
        add("Uploading... ", "Téléversement... ", "Uploading... ", "Inapakia... ", "Biriko birashirwako... ");
        add("Recording   ", "Enregistrement   ", "Recording   ", "Inarekodi   ", "Biriko birafata ijwi   ");
        add("Replying to ", "Réponse à ", "Replying to ", "Unajibu ", "Wishura ");
        add("Remove this screenshot?", "Supprimer cette capture d'écran ?", "Remove this screenshot?", "Ufute picha hii ya skrini?", "Usibe iyi foto ya écran?");
        add("Had an issue? Contact us at\nmaisonmk@maisonmk.online", "Un problème ? Contactez-nous à\nmaisonmk@maisonmk.online", "Had an issue? Contact us at\nmaisonmk@maisonmk.online", "Una tatizo? Wasiliana nasi kupitia\nmaisonmk@maisonmk.online", "Ufise ikibazo? Twandikire kuri\nmaisonmk@maisonmk.online");
        add("No saved notes yet.\n\nWhile you read a document or watch a video, tap the 🔖 button to save the spot. You will find it here.", "Aucune note enregistrée.\n\nPendant la lecture d'un document ou d'une vidéo, touchez le bouton 🔖 pour enregistrer votre position. Vous la retrouverez ici.", "No saved notes yet.\n\nWhile you read a document or watch a video, tap the 🔖 button to save the spot. You will find it here.", "Bado hakuna maelezo yaliyohifadhiwa.\n\nUnaposoma hati au kutazama video, gusa kitufe cha 🔖 kuhifadhi ulipoishia. Utayapata hapa.", "Nta twandiko turabitswe.\n\nMu gihe usoma inyandiko canke uraba video, kanda 🔖 kugira ubike aho ugeze. Uzobisanga ngaha.");
        add("Save page ", "Enregistrer la page ", "Save page ", "Hifadhi ukurasa ", "Bika urupapuro ");
        add("Your note", "Votre note", "Your note", "Dokezo lako", "Akandiko kawe");
        add("Admin: premium price (", "Administrateur : prix Premium (", "Admin: premium price (", "Msimamizi: bei ya Premium (", "Umuyobozi: igiciro ca Premium (");
        add("Current price: ", "Prix actuel : ", "Current price: ", "Bei ya sasa: ", "Igiciro kiriho ubu: ");
        add("New price in BIF, e.g. ", "Nouveau prix en BIF, ex. ", "New price in BIF, e.g. ", "Bei mpya kwa BIF, mfano ", "Igiciro gishasha muri BIF, akarorero ");
        add("Student's account email", "E-mail du compte de l'étudiant", "Student's account email", "Barua pepe ya akaunti ya mwanafunzi", "Imeri ya konti y'umunyeshure");
        add("If an account exists for ", "Si un compte existe pour ", "If an account exists for ", "Ikiwa akaunti ipo kwa ", "Nimba konti iriho kuri ");
        add("Resend code (", "Renvoyer le code (", "Resend code (", "Tuma msimbo tena (", "Rungika kode kandi (");
        add("Page ", "Page ", "Page ", "Ukurasa ", "Urupapuro ");
        add("Loading page ", "Chargement de la page ", "Loading page ", "Inapakia ukurasa ", "Biriko birafungura urupapuro ");
        add("Question ", "Question ", "Question ", "Swali ", "Ikibazo ");
        add("Screenshots (", "Captures d'écran (", "Screenshots (", "Picha za skrini (", "Amafoto ya écran (");
        add("No results for \"", "Aucun résultat pour \"", "No results for \"", "Hakuna matokeo ya \"", "Nta vyabonetse kuri \" ");
        add("You can attach up to ", "Vous pouvez joindre jusqu'à ", "You can attach up to ", "Unaweza kuambatisha hadi ", "Urashobora gushirako gushika kuri ");
        add("You can add up to ", "Vous pouvez ajouter jusqu'à ", "You can add up to ", "Unaweza kuongeza hadi ", "Urashobora kwongerako gushika kuri ");
        add("Status: ", "Statut : ", "Status: ", "Hali: ", "Uko vyifashe: ");
        add("Uploading ", "Téléversement ", "Uploading ", "Inapakia ", "Biriko birashirwako ");
        add("Sending photo ", "Envoi de la photo ", "Sending photo ", "Inatuma picha ", "Biriko birarungika ifoto ");
        add("You can send up to ", "Vous pouvez envoyer jusqu'à ", "You can send up to ", "Unaweza kutuma hadi ", "Urashobora kurungika gushika kuri ");
        add("Locked: \"", "Verrouillé : \"", "Locked: \"", "Imefungwa: \"", "Ifunze: \" ");
        add("Pay ", "Payer ", "Pay ", "Lipa ", "Riha ");
        add("Contact: ", "Contact : ", "Contact: ", "Mawasiliano: ", "Aho bovuganira: ");
        add("Continuing from ", "Reprise à partir de ", "Continuing from ", "Inaendelea kutoka ", "Ibandanya kuva kuri ");
        add("Saved ", "Enregistré ", "Saved ", "Imehifadhiwa ", "Vyabitswe ");
        add("Review my mistakes (", "Revoir mes erreurs (", "Review my mistakes (", "Pitia makosa yangu (", "Subira urabe amakosa yanje (");
        add("Screenshot ", "Capture d’écran ", "Screenshot ", "Picha ya skrini ", "Ifoto ya écran ");
        add("Start your streak today", "Commencez votre série aujourd’hui", "Start your streak today", "Anza mfululizo wako leo", "Tangu uruhererekane rwawe uyu munsi");
        add("Study today to keep your streak", "Étudiez aujourd’hui pour maintenir votre série", "Study today to keep your streak", "Soma leo ili uendelee na mfululizo wako", "Iga uyu munsi kugira ugumane uruhererekane rwawe");
        add("Open any lesson to begin", "Ouvrez une leçon pour commencer", "Open any lesson to begin", "Fungua somo lolote ili kuanza", "Fungura inyigisho iyo ari yo yose kugira utangure");
        add("Great job, you studied today", "Bravo, vous avez étudié aujourd’hui", "Great job, you studied today", "Hongera, umesoma leo", "Ni vyiza cane, wize uyu munsi");
        add("You are all caught up", "Vous êtes à jour", "You are all caught up", "Umesoma arifa zote", "Nta bimenyeshwa bishasha bisigaye");
        add("Just now", "À l’instant", "Just now", "Hivi sasa", "Ubu nyene");
        add("Yesterday", "Hier", "Yesterday", "Jana", "Ejo hahise");
        add("Earlier", "Plus tôt", "Earlier", "Zamani", "Imbere y’aho");
        add("No comments yet. Be the first to comment!", "Aucun commentaire pour le moment. Soyez le premier à commenter !", "No comments yet. Be the first to comment!", "Bado hakuna maoni. Kuwa wa kwanza kutoa maoni!", "Nta vyiyumviro birabaho. Ba uwa mbere kugira ico uvuga!");
        add("No questions yet. Tap \"Ask the teacher\" if something is not clear.", "Aucune question pour le moment. Touchez \"Demander à l’enseignant\" si quelque chose n’est pas clair.", "No questions yet. Tap \"Ask the teacher\" if something is not clear.", "Bado hakuna maswali. Gusa \"Muulize mwalimu\" ikiwa kuna jambo haliko wazi.", "Nta bibazo birabaho. Kanda \"Baza umwigisha\" nimba hari ico utatahura.");
        add("Administrator", "Administrateur", "Administrator", "Msimamizi", "Umuyobozi");
        add("Student", "Étudiant", "Student", "Mwanafunzi", "Umunyeshure");
        add("REVIEW", "RÉVISER", "REVIEW", "PITIA TENA", "SUBIRA URABE");
        add("CONTINUE LEARNING", "CONTINUER À APPRENDRE", "CONTINUE LEARNING", "ENDELEA KUJIFUNZA", "BANDANYA KWIGA");
        add("Make FREE", "Rendre GRATUIT", "Make FREE", "Fanya BURE", "Bigire ubuntu");
        add("Make PRO", "Passer en PRO", "Make PRO", "Fanya PRO", "Bigire PRO");
        add("Recent photos", "Photos récentes", "Recent photos", "Picha za hivi karibuni", "Amafoto aheruka");
        add("At ", "À ", "At ", "Saa ", "Isaha ya ");
        add("Video", "Vidéo", "Video", "Video", "Video");
        add("PDF", "PDF", "PDF", "PDF", "PDF");
        add("Change state", "Modifier l’état", "Change state", "Badilisha hali", "Hindura uko vyifashe");
        add("Albums", "Albums", "Albums", "Albamu", "Ama-alubumu");
        add("Saving... ", "Enregistrement... ", "Saving... ", "Inahifadhi... ", "Biriko birabika... ");
        add("Uploading your video...", "Téléversement de votre vidéo...", "Uploading your video...", "Inapakia video yako...", "Biriko birashirako video yawe...");
        add("Almost done...", "Presque terminé...", "Almost done...", "Karibu kukamilika...", "Biriko birahera...");
        add("No comments yet.", "Aucun commentaire pour le moment.", "No comments yet.", "Bado hakuna maoni.", "Nta vyiyumviro birabaho.");
        add("No questions yet.", "Aucune question pour le moment.", "No questions yet.", "Bado hakuna maswali.", "Nta bibazo birabaho.");
        add("Final test", "Test final", "Final test", "Mtihani wa mwisho", "Ikizami ca nyuma");
        add("Watched - watch again", "Regardé - regarder à nouveau", "Watched - watch again", "Imetazamwa - tazama tena", "Vyaramaze kurabwa - subira urabe");
        add("Resume video from", "Reprendre la vidéo à partir de", "Resume video from", "Endelea kutazama video kutoka", "Bandanya urabe video uhereye kuri");
        add("Course completed - tap to undo", "Cours terminé - touchez pour annuler", "Course completed - tap to undo", "Kozi imekamilika - gusa kufuta", "Inyigisho yaheze - kanda kugira uhagarike");
        add("Mark course as complete", "Marquer le cours comme terminé", "Mark course as complete", "Weka kozi kuwa imekamilika", "Shira ko inyigisho yaheze");
        add("Waiting...", "En attente...", "Waiting...", "Inasubiri...", "Birarindiriwe...");
        add("Share", "Partager", "Share", "Shiriki", "Sangiza abandi");
        add("Refresh status", "Actualiser le statut", "Refresh status", "Onyesha hali upya", "Subiramwo uko vyifashe");
        add("Files", "Fichiers", "Files", "Faili", "Amadosiye");
        add("Allow access", "Autoriser l’accès", "Allow access", "Ruhusu ufikiaji", "Emera gushikira");
        add("Choose another PDF", "Choisir un autre PDF", "Choose another PDF", "Chagua PDF nyingine", "Hitamwo iyindi PDF");
        add("Choose another cover", "Choisir une autre couverture", "Choose another cover", "Chagua jalada jingine", "Hitamwo urundi rupapuro rw'imbere");
        add("Add more screenshots", "Ajouter d’autres captures d’écran", "Add more screenshots", "Ongeza picha zaidi za skrini", "Ongerako ayandi mafoto ya écran");
        add("No pictures yet (add at least 1)", "Aucune image pour le moment (ajoutez-en au moins 1)", "No pictures yet (add at least 1)", "Bado hakuna picha (ongeza angalau 1)", "Nta mafoto arahari (ongerako n'imiburiburi 1)");
        add("Liked", "Aimé", "Liked", "Umependa", "Warakunze");
        add("Watched", "Regardé", "Watched", "Imetazamwa", "Vyabonetse");
        add("Today", "Aujourd’hui", "Today", "Leo", "Uyu munsi");
        add("Home", "Accueil", "Home", "Nyumbani", "Ahabanza");
        add("Videos", "Vidéos", "Videos", "Video", "Amavideo");
        add("Profile", "Profil", "Profile", "Wasifu", "Umwirondoro");
        add("Comments", "Commentaires", "Comments", "Maoni", "Ivyiyumviro");
        add("Liked", "Aimé", "Liked", "Umependa", "Warakunze");
        add("New quiz", "Nouveau quiz", "New quiz", "Jaribio jipya", "Ikibazo gishasha");
        add("Edit quiz", "Modifier le quiz", "Edit quiz", "Hariri jaribio", "Hindura ikibazo");
        add("Close", "Fermer", "Close", "Funga", "Funga");
        add("Again", "Encore", "Again", "Tena", "Kandi");
        add("Edit note", "Modifier la note", "Edit note", "Hariri dokezo", "Hindura akandiko");
        add("Add note", "Ajouter une note", "Add note", "Ongeza dokezo", "Ongerako akandiko");
        add("Read the PDF", "Lire le PDF", "Read the PDF", "Soma PDF", "Soma PDF");
        add("Unlock (PRO)", "Débloquer (PRO)", "Unlock (PRO)", "Fungua (PRO)", "Fungura (PRO)");
        add("Open chat", "Ouvrir la discussion", "Open chat", "Fungua gumzo", "Fungura ubutumwa");
        add("Tap to practise again", "Touchez pour vous entraîner à nouveau", "Tap to practise again", "Gusa kufanya mazoezi tena", "Kanda wongere wimenyereze");
        add("Time ran out.", "Le temps est écoulé.", "Time ran out.", "Muda umeisha.", "Igihe carangiye.");
        add("Attempts left:", "Tentatives restantes :", "Attempts left:", "Majaribio yaliyobaki:", "Igerageza zisigaye:");
        add("Locked · pass the lesson quizzes first", "Verrouillé · réussissez d’abord les quiz des leçons", "Locked · pass the lesson quizzes first", "Imefungwa · faulu kwanza majaribio ya masomo", "Ifunze · banza utsinde ibibazo vy'inyigisho");
        // Keep exact spellings aligned with all Android locale string resources.
        add("Create your account", "Créer votre compte", "Create your account", "Fungua akaunti yako", "Fungura konti yawe");
        add("Terms of Service", "Conditions d’utilisation", "Terms of Service", "Masharti ya huduma", "Amategeko yo gukoresha");
        add("Log out", "Se déconnecter", "Log out", "Toka", "Gusohoka");
        add("Payment history", "Historique des paiements", "Payment history", "Historia ya malipo", "Amateka y’amahera yishuwe");
        add("HELP & FEEDBACK", "AIDE ET COMMENTAIRES", "HELP & FEEDBACK", "MSAADA NA MAONI", "UBUFASHA N’IVYIYUMVIRO");
        add("Privacy Policy", "Politique de confidentialité", "Privacy Policy", "Sera ya faragha", "Amategeko y’ibanga");
    }

    private static void add(String en, String fr, String enOut, String sw, String rn) {
        WORDS.put(en, new String[]{fr, enOut, sw, rn});
    }

    private LanguageManager() { }

    public static String getLanguage(Context c) {
        String code = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "fr");
        return ("fr".equals(code) || "en".equals(code) || "sw".equals(code) || "rn".equals(code)) ? code : "fr";
    }

    public static void setLanguage(Context c, String code) {
        if (!"fr".equals(code) && !"en".equals(code) && !"sw".equals(code) && !"rn".equals(code)) code = "fr";
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, code).apply();
    }

    public static int languageIndex(Context c) {
        String code = getLanguage(c);
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return i;
        return 0;
    }

    public static String languageButtonLabel(Context c) {
        return "🌐  " + NAMES[languageIndex(c)];
    }

    /** Allows first-time users to choose a language before signing in or registering. */
    public static void showLanguagePicker(final Activity activity) {
        new Builder(activity)
                .setTitle(tr(activity, "Choose your language"))
                .setSingleChoiceItems(NAMES, languageIndex(activity), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        setLanguage(activity, CODES[which]);
                        dialog.dismiss();
                        activity.recreate();
                    }
                })
                .setNegativeButton(tr(activity, "Cancel"), null)
                .show();
    }

    public static Context wrap(Context context) {
        String code = getLanguage(context);
        Locale locale = new Locale(code);
        Locale.setDefault(locale);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        return context.createConfigurationContext(config);
    }

    private static String[] findPhraseRow(Context context, String value) {
        String[] row = WORDS.get(value);
        if (row != null) return row;
        int sourceIndex = 0;
        try {
            Locale resourceLocale = context.getResources().getConfiguration().locale;
            if (resourceLocale != null) {
                String language = resourceLocale.getLanguage();
                sourceIndex = "en".equals(language) ? 1 : "sw".equals(language) ? 2 : "rn".equals(language) ? 3 : 0;
            }
        } catch (Exception ignored) { }
        for (String[] candidate : WORDS.values()) {
            if (candidate != null && candidate.length >= 4 && value.equals(candidate[sourceIndex])) return candidate;
        }
        // Fallback for a phrase that was created in a different locale context.
        for (String[] candidate : WORDS.values()) {
            if (candidate != null) {
                for (int i = 0; i < candidate.length; i++) if (value.equals(candidate[i])) return candidate;
            }
        }
        return null;
    }

    /** Translates only known interface phrases; user-created course data and messages stay intact. */
    public static String tr(Context context, CharSequence source) {
        if (source == null) return "";
        String value = source.toString();
        String code = getLanguage(context);
        int index = "en".equals(code) ? 1 : "sw".equals(code) ? 2 : "rn".equals(code) ? 3 : 0;
        String[] exact = findPhraseRow(context, value);
        if (exact == null && value.indexOf("\\n") >= 0) exact = findPhraseRow(context, value.replace("\\n", "\n"));
        if (exact == null && value.indexOf('\n') >= 0) exact = findPhraseRow(context, value.replace("\n", "\\n"));
        if (exact != null) return exact[index];

        // Localize dynamic status lines while retaining numbers and user-authored names.
        Matcher reminderStreak = Pattern.compile("^Keep your (\\d+)-day streak alive$").matcher(value);
        if (reminderStreak.matches()) {
            String n = reminderStreak.group(1);
            if ("fr".equals(code)) return "Préservez votre série de " + n + " jours";
            if ("sw".equals(code)) return "Endelea na mfululizo wako wa siku " + n + "";
            if ("rn".equals(code)) return "Bandanya uruhererekane rw'imisi " + n + "";
        }
        Matcher chatAccessibility = Pattern.compile("^Chat, (\\d+) unread$").matcher(value);
        if (chatAccessibility.matches()) {
            String n = chatAccessibility.group(1);
            if ("fr".equals(code)) return "Discussion, " + n + " non lus";
            if ("sw".equals(code)) return "Gumzo, ujumbe " + n + " haujasomwa";
            if ("rn".equals(code)) return "Ibiganiro, ubutumwa " + n + " butarasomwa";
        }
        Matcher chatUnread = Pattern.compile("^Chat with friends  \\((\\d+) new\\)$").matcher(value);
        if (chatUnread.matches()) {
            String n = chatUnread.group(1);
            if ("fr".equals(code)) return "Discuter avec des amis (" + n + " nouveaux)";
            if ("sw".equals(code)) return "Gumzo na marafiki (" + n + " mipya)";
            if ("rn".equals(code)) return "Rungikiranira n'abagenzi (" + n + " mishasha)";
        }
        Matcher streak = Pattern.compile("^(\\d+) day(?:s)? in a row$").matcher(value);
        if (streak.matches()) {
            String n = streak.group(1);
            if ("fr".equals(code)) return n + ("1".equals(n) ? " jour d’affilée" : " jours d’affilée");
            if ("sw".equals(code)) return "Siku " + n + " mfululizo";
            if ("rn".equals(code)) return "Imisi " + n + " ikurikirana";
        }
        Matcher bestStreak = Pattern.compile("^Great job, you studied today  ·  best (\\d+)$").matcher(value);
        if (bestStreak.matches()) {
            String n = bestStreak.group(1);
            if ("fr".equals(code)) return "Bravo, vous avez étudié aujourd’hui · record " + n;
            if ("sw".equals(code)) return "Hongera, umesoma leo · rekodi " + n;
            if ("rn".equals(code)) return "Ni vyiza cane, wize uyu munsi · amanota meza " + n;
        }
        Matcher quizDone = Pattern.compile("^Done today(?:  ·  best (\\d+)%?)?  ·  tap to practise again$").matcher(value);
        if (quizDone.matches()) {
            String best = quizDone.group(1);
            if ("fr".equals(code)) return "Terminé aujourd’hui" + (best == null ? "" : " · meilleur score " + best + "%") + " · touchez pour vous entraîner à nouveau";
            if ("sw".equals(code)) return "Imekamilika leo" + (best == null ? "" : " · alama bora " + best + "%") + " · gusa kufanya mazoezi tena";
            if ("rn".equals(code)) return "Vyaraheze uyu munsi" + (best == null ? "" : " · amanota meza " + best + "%") + " · kanda wongere wimenyereze";
        }
        Matcher quizCount = Pattern.compile("^(\\d+) questions about what you learn  ·  2 min$").matcher(value);
        if (quizCount.matches()) {
            String n = quizCount.group(1);
            if ("fr".equals(code)) return n + " questions sur ce que vous apprenez · 2 min";
            if ("sw".equals(code)) return "Maswali " + n + " kuhusu unachojifunza · dakika 2";
            if ("rn".equals(code)) return "Ibibazo " + n + " ku vyo uriko uriga · iminota 2";
        }
        Matcher commentsCount = Pattern.compile("^Comments \\((\\d+)\\)$").matcher(value);
        if (commentsCount.matches()) {
            String n = commentsCount.group(1);
            if ("fr".equals(code)) return "Commentaires (" + n + ")";
            if ("sw".equals(code)) return "Maoni (" + n + ")";
            if ("rn".equals(code)) return "Ivyiyumviro (" + n + ")";
        }
        Matcher questionCountUpper = Pattern.compile("^(\\d+) QUESTIONS?$").matcher(value);
        if (questionCountUpper.matches()) {
            String n = questionCountUpper.group(1);
            if ("fr".equals(code)) return n + ("1".equals(n) ? " QUESTION" : " QUESTIONS");
            if ("sw".equals(code)) return "MASWALI " + n;
            if ("rn".equals(code)) return "IBIBAZO " + n;
        }
        Matcher questionCountLower = Pattern.compile("^(\\d+) questions$").matcher(value);
        if (questionCountLower.matches()) {
            String n = questionCountLower.group(1);
            if ("fr".equals(code)) return n + ("1".equals(n) ? " question" : " questions");
            if ("sw".equals(code)) return "Maswali " + n;
            if ("rn".equals(code)) return "Ibibazo " + n;
        }
        Matcher progressLine = Pattern.compile("^Your progress: (\\d+)%  \\((\\d+) of (\\d+) done\\)$").matcher(value);
        if (progressLine.matches()) {
            String pct = progressLine.group(1), done = progressLine.group(2), total = progressLine.group(3);
            if ("fr".equals(code)) return "Votre progression : " + pct + " % (" + done + " sur " + total + " terminés)";
            if ("sw".equals(code)) return "Maendeleo yako: " + pct + "% (" + done + " kati ya " + total + " yamekamilika)";
            if ("rn".equals(code)) return "Iterambere ryawe: " + pct + "% (" + done + " muri " + total + " vyaraheze)";
        }
        Matcher questionPage = Pattern.compile("^Question (\\d+) of (\\d+)$").matcher(value);
        if (questionPage.matches()) {
            String current = questionPage.group(1), total = questionPage.group(2);
            if ("fr".equals(code)) return "Question " + current + " sur " + total;
            if ("sw".equals(code)) return "Swali " + current + " kati ya " + total;
            if ("rn".equals(code)) return "Ikibazo " + current + " kuri " + total;
        }
        Matcher recording = Pattern.compile("^Recording\\s+(\\d+:\\d{2})$").matcher(value);
        if (recording.matches()) {
            String time = recording.group(1);
            if ("fr".equals(code)) return "Enregistrement   " + time;
            if ("sw".equals(code)) return "Inarekodi   " + time;
            if ("rn".equals(code)) return "Biriko birafata amajwi   " + time;
        }
        Matcher pageCounter = Pattern.compile("^Page (\\d+) of (\\d+)$").matcher(value);
        if (pageCounter.matches()) {
            if ("sw".equals(code)) return "Ukurasa " + pageCounter.group(1) + " kati ya " + pageCounter.group(2);
            if ("rn".equals(code)) return "Urupapuro " + pageCounter.group(1) + " kuri " + pageCounter.group(2);
            if ("fr".equals(code)) return "Page " + pageCounter.group(1) + " sur " + pageCounter.group(2);
        }
        Matcher resumeVideo = Pattern.compile("^Resume video from (.+)$").matcher(value);
        if (resumeVideo.matches()) {
            String t = resumeVideo.group(1);
            if ("fr".equals(code)) return "Reprendre la vidéo à partir de " + t;
            if ("sw".equals(code)) return "Endelea kutazama video kutoka " + t;
            if ("rn".equals(code)) return "Bandanya urabe video uhereye kuri " + t;
        }
        Matcher finalTest = Pattern.compile("^(.+)  ·  Final test$").matcher(value);
        if (finalTest.matches()) {
            if ("fr".equals(code)) return finalTest.group(1) + " · Test final";
            if ("sw".equals(code)) return finalTest.group(1) + " · Mtihani wa mwisho";
            if ("rn".equals(code)) return finalTest.group(1) + " · Ikizami ca nyuma";
        }
        Matcher waiting = Pattern.compile("^  \\((\\d+) more waiting\\)$").matcher(value);
        if (waiting.matches()) {
            String n = waiting.group(1);
            if ("fr".equals(code)) return "  (" + n + " en attente)";
            if ("sw".equals(code)) return "  (" + n + " zinasubiri)";
            if ("rn".equals(code)) return "  (" + n + " zirindiriye)";
        }
        Matcher progress = Pattern.compile("^(\\d+)% complete$").matcher(value);
        if (progress.matches()) {
            String n = progress.group(1);
            if ("fr".equals(code)) return n + " % terminé";
            if ("sw".equals(code)) return "Imekamilika kwa " + n + "%";
            if ("rn".equals(code)) return "Vyuzuye ku rugero rwa " + n + "%";
        }
        Matcher downloads = Pattern.compile("^(\\d+) lessons? saved  -  (.+) used  -  (.+) free on the phone$").matcher(value);
        if (downloads.matches()) {
            String n = downloads.group(1), used = downloads.group(2), free = downloads.group(3);
            if ("fr".equals(code)) return n + " leçon(s) enregistrée(s) · " + used + " utilisés · " + free + " libres sur le téléphone";
            if ("sw".equals(code)) return "Masomo " + n + " yamehifadhiwa · " + used + " yametumika · " + free + " yamebaki kwenye simu";
            if ("rn".equals(code)) return "Inyigisho " + n + " zabitswe · " + used + " zakoreshejwe · " + free + " ziracari muri telefone";
        }
        Matcher unread = Pattern.compile("^You have (\\d+) new (notification|notifications)$").matcher(value);
        if (unread.matches()) {
            String n = unread.group(1);
            if ("fr".equals(code)) return "Vous avez " + n + " nouvelle(s) notification(s)";
            if ("sw".equals(code)) return "Una arifa " + n + " mpya";
            if ("rn".equals(code)) return "Ufise ibimenyeshwa bishasha " + n;
        }
        Matcher minAgo = Pattern.compile("^(\\d+) min ago$").matcher(value);
        if (minAgo.matches()) {
            String n = minAgo.group(1);
            if ("fr".equals(code)) return "Il y a " + n + " min";
            if ("sw".equals(code)) return "Dakika " + n + " zilizopita";
            if ("rn".equals(code)) return "Haciye iminota " + n;
        }
        Matcher hoursAgo = Pattern.compile("^(\\d+) h ago$").matcher(value);
        if (hoursAgo.matches()) {
            String n = hoursAgo.group(1);
            if ("fr".equals(code)) return "Il y a " + n + " h";
            if ("sw".equals(code)) return "Saa " + n + " zilizopita";
            if ("rn".equals(code)) return "Haciye amasaha " + n;
        }
        Matcher daysAgo = Pattern.compile("^(\\d+) days ago$").matcher(value);
        if (daysAgo.matches()) {
            String n = daysAgo.group(1);
            if ("fr".equals(code)) return "Il y a " + n + " jours";
            if ("sw".equals(code)) return "Siku " + n + " zilizopita";
            if ("rn".equals(code)) return "Haciye imisi " + n;
        }
        Matcher noMessages = Pattern.compile("^No messages yet\\.?\\nSay hello to (.+)!$").matcher(value);
        if (noMessages.matches()) {
            String name = noMessages.group(1);
            if ("fr".equals(code)) return "Aucun message pour le moment.\nDites bonjour à " + name + " !";
            if ("sw".equals(code)) return "Bado hakuna ujumbe.\nMsalimie " + name + "!";
            if ("rn".equals(code)) return "Nta butumwa burabaho.\nRamutsa " + name + "!";
        }
        Matcher sendPhotos = Pattern.compile("^Send (\\d+)(?: photo| photos)$").matcher(value);
        if (sendPhotos.matches()) {
            String n = sendPhotos.group(1);
            if ("fr".equals(code)) return "Envoyer " + n + ("1".equals(n) ? " photo" : " photos");
            if ("sw".equals(code)) return "Tuma picha " + n;
            if ("rn".equals(code)) return "Rungika amafoto " + n;
        }
        Matcher sendingPhoto = Pattern.compile("^Sending photo (\\d+) of (\\d+)\\.\\.\\.$").matcher(value);
        if (sendingPhoto.matches()) {
            String n = sendingPhoto.group(1), total = sendingPhoto.group(2);
            if ("fr".equals(code)) return "Envoi de la photo " + n + " sur " + total + "...";
            if ("sw".equals(code)) return "Inatuma picha " + n + " kati ya " + total + "...";
            if ("rn".equals(code)) return "Biriko birarungika ifoto " + n + " kuri " + total + "...";
        }
        Matcher replying = Pattern.compile("^Replying to (.+)   ✕ cancel$").matcher(value);
        if (replying.matches()) {
            String name = replying.group(1);
            if ("fr".equals(code)) return "Réponse à " + name + "   ✕ annuler";
            if ("sw".equals(code)) return "Unamjibu " + name + "   ✕ ghairi";
            if ("rn".equals(code)) return "Wishura " + name + "   ✕ rekeraho";
        }
        Matcher you = Pattern.compile("^(.+) \\(you\\)$").matcher(value);
        if (you.matches()) {
            if ("fr".equals(code)) return you.group(1) + " (vous)";
            if ("sw".equals(code)) return you.group(1) + " (wewe)";
            if ("rn".equals(code)) return you.group(1) + " (wewe)";
        }
        Matcher saveMeta = Pattern.compile("^(Video|PDF)  -  (.+?)(?:  -  saved (.+))?$").matcher(value);
        if (saveMeta.matches()) {
            String kind = "Video".equals(saveMeta.group(1)) ? ("fr".equals(code) ? "Vidéo" : "Video") : "PDF";
            String size = saveMeta.group(2), date = saveMeta.group(3);
            if ("fr".equals(code)) return kind + " · " + size + (date == null ? "" : " · enregistré le " + date);
            if ("sw".equals(code)) return kind + " · " + size + (date == null ? "" : " · ilihifadhiwa " + date);
            if ("rn".equals(code)) return kind + " · " + size + (date == null ? "" : " · vyabitswe " + date);
        }

        // Translate common dynamic prefixes without altering user data appended after them.
        if (value.startsWith("Remove \"")) {
            int end = value.indexOf("\" from this phone?");
            if (end > 8 && value.endsWith("You can save it again later.")) {
                String item = value.substring(8, end);
                String suffix = "fr".equals(code) ? "\" de ce téléphone ? Vous pourrez l'enregistrer à nouveau plus tard."
                        : "sw".equals(code) ? "\" kwenye simu hii? Unaweza kuihifadhi tena baadaye."
                        : "rn".equals(code) ? "\" kuri iyi telefone? Ushobora kuyibika kandi mu nyuma."
                        : "\" from this phone? You can save it again later.";
                return ("fr".equals(code) ? "Retirer \"" : "sw".equals(code) ? "Ondoa \"" : "rn".equals(code) ? "Kuraho \"" : "Remove \"") + item + suffix;
            }
        }
        if (value.startsWith("\"") && value.endsWith(" will be removed for all students.")) {
            String title = value.substring(1, value.length() - " will be removed for all students.".length() - 1);
            String suffix = "fr".equals(code) ? " sera supprimé pour tous les étudiants."
                    : "sw".equals(code) ? " itaondolewa kwa wanafunzi wote."
                    : "rn".equals(code) ? " izokurwaho ku banyeshure bose."
                    : " will be removed for all students.";
            return "\"" + title + "\"" + suffix;
        }
        String courseRemoveEnd = " from this course? Students will no longer see it.";
        if (value.startsWith("Remove \"" ) && value.endsWith(courseRemoveEnd)) {
            int end = value.indexOf("\" from this course?");
            if (end > 8) {
                String title = value.substring(8, end);
                String start = "fr".equals(code) ? "Retirer \"" : "sw".equals(code) ? "Ondoa \"" : "rn".equals(code) ? "Kuraho \"" : "Remove \"";
                String tail = "fr".equals(code) ? "\" de ce cours ? Les étudiants ne le verront plus."
                        : "sw".equals(code) ? "\" kwenye kozi hii? Wanafunzi hawataiona tena."
                        : "rn".equals(code) ? "\" muri iyi nyigisho? Abanyeshure ntibazosubira kuyibona."
                        : "\" from this course? Students will no longer see it.";
                return start + title + tail;
            }
        }
        String courseDeleteEnd = " with its pictures and video will be removed for all students.";
        if (value.startsWith("\"") && value.endsWith(courseDeleteEnd)) {
            String title = value.substring(1, value.length() - courseDeleteEnd.length() - 1);
            String tail = "fr".equals(code) ? "\" et ses images et vidéos seront supprimées pour tous les étudiants."
                    : "sw".equals(code) ? "\" pamoja na picha na video zake vitaondolewa kwa wanafunzi wote."
                    : "rn".equals(code) ? "\" hamwe n'amafoto na video bizokurwaho ku banyeshure bose."
                    : courseDeleteEnd;
            return "\"" + title + tail;
        }
        String bookDeleteEnd = " and its physical copy requests will be removed.";
        if (value.startsWith("\"") && value.endsWith(bookDeleteEnd)) {
            String title = value.substring(1, value.length() - bookDeleteEnd.length() - 1);
            String tail = "fr".equals(code) ? "\" et ses demandes d'exemplaires physiques seront supprimées."
                    : "sw".equals(code) ? "\" pamoja na maombi ya nakala zake yataondolewa."
                    : "rn".equals(code) ? "\" hamwe n'ibisabwa vy'ibitabu vy'impapuro bizokurwaho."
                    : bookDeleteEnd;
            return "\"" + title + tail;
        }
        String orderSuffix = "\nWe will contact you to confirm the order.";
        if (value.startsWith("\"") && value.endsWith(orderSuffix)) {
            String title = value.substring(1, value.length() - orderSuffix.length() - 1);
            String tail = "fr".equals(code) ? "\"\nNous vous contacterons pour confirmer la commande."
                    : "sw".equals(code) ? "\"\nTutawasiliana nawe kuthibitisha agizo."
                    : "rn".equals(code) ? "\"\nTuzokuvugisha kugira twemeze ivyo watumije."
                    : "\"" + orderSuffix;
            return "\"" + title + tail;
        }
        if (value.startsWith("This lesson needs about ") && value.contains(" but the phone has only ")
                && value.endsWith(" free. Remove some downloads or other files and try again.")) {
            int split = value.indexOf(" but the phone has only ");
            String needed = value.substring("This lesson needs about ".length(), split);
            String rest = value.substring(split + " but the phone has only ".length());
            String marker = " free. Remove some downloads or other files and try again.";
            String free = rest.substring(0, rest.length() - marker.length());
            if ("fr".equals(code)) return "Cette leçon nécessite environ " + needed + " mais le téléphone ne dispose que de " + free + " libres. Supprimez des téléchargements ou d'autres fichiers, puis réessayez.";
            if ("sw".equals(code)) return "Somo hili linahitaji takriban " + needed + " lakini simu ina nafasi ya " + free + " tu. Ondoa vipakuliwa au faili nyingine kisha ujaribu tena.";
            if ("rn".equals(code)) return "Iri somo rikenera nka " + needed + " ariko telefone ifise " + free + " gusa. Kuraho ivyo wavanye canke ayandi madosiye hanyuma ugerageze kandi.";
        }
        if (value.startsWith("Saving \"" ) && value.endsWith("... You can leave this screen; it continues in the background.")) {
            int end = value.indexOf("\"... You can leave");
            if (end > 7) {
                String title = value.substring(8, end);
                String tail = "fr".equals(code) ? "\"... Vous pouvez quitter cet écran ; le téléchargement continuera en arrière-plan."
                        : "sw".equals(code) ? "\"... Unaweza kutoka kwenye skrini hii; itaendelea chinichini."
                        : "rn".equals(code) ? "\"... Urashobora kuva kuri iyi écran; bizobandanya inyuma."
                        : "\"... You can leave this screen; it continues in the background.";
                return ("fr".equals(code) ? "Enregistrement de \"" : "sw".equals(code) ? "Inahifadhi \"" : "rn".equals(code) ? "Biriko birabika \"" : "Saving \"" ) + title + tail;
            }
        }
        if (value.matches("[0-9]+ picture\\(s\\) were not added \\(maximum [0-9]+\\)\\.")) {
            String[] n = value.replaceAll("[^0-9]", " ").trim().split(" +");
            if (n.length >= 2) {
                if ("fr".equals(code)) return n[0] + " image(s) n'ont pas été ajoutées (maximum " + n[1] + ").";
                if ("sw".equals(code)) return "Picha " + n[0] + " hazikuongezwa (kiwango cha juu " + n[1] + ").";
                if ("rn".equals(code)) return "Amafoto " + n[0] + " ntiyashizweko (ntarengwa " + n[1] + ").";
            }
        }
        if (value.matches("[0-9]+ file\\(s\\) were not added \\(maximum [0-9]+\\)\\.")) {
            String[] n = value.replaceAll("[^0-9]", " ").trim().split(" +");
            if (n.length >= 2) {
                if ("fr".equals(code)) return n[0] + " fichier(s) n'ont pas été ajoutés (maximum " + n[1] + ").";
                if ("sw".equals(code)) return "Faili " + n[0] + " hazikuongezwa (kiwango cha juu " + n[1] + ").";
                if ("rn".equals(code)) return "Amadosiye " + n[0] + " ntiyashizweko (ntarengwa " + n[1] + ").";
            }
        }
        String[] prefixes = {
            "Admin: premium price (", "Current price: ", "New price in BIF, e.g. ", "Student's account email",
            "If an account exists for ", "Resend code (", "Page ", "Loading page ", "Question ",
            "Screenshots (", "No results for \"", "Your progress: ", "You can attach up to ",
            "You can add up to ", "Enter the email of the account.", "Status: ", "Uploading ",
            "Sending photo ", "You can send up to ", "Locked: \"", "Pay ", "Contact: ",
            "Continuing from ", "Saved ", "Review my mistakes (", "Admin: premium price (",
            "Daily study reminder: ", "🔔  Daily study reminder: ", "Remove \"", "Saving \"",
            "Back to page ", "Send ", "Add at least one picture (up to ", "A course can have up to ",
            "No email app found on this phone. Please write to ", "This lesson needs about ",
            "You can try this again in ", "Your friends type this username to find you and start a chat. ",
            "Your old chats stay as they are. Tell your friends your new username ", "Your username:  @",
            "Your phone number", "Your question goes to the teacher   ✕ cancel", "✕ Quit", "Recording   ",
            "Contact developer: ", "Replying to ", "Downloading... ", "Uploading... ",
            "Screenshot ", "No messages yet.\nSay hello to ", "At ", "Saving... ", "Last updated: ",
            "Recording   ", "Save page ", "Recent photos (", "⏰  Remind me at ", "Comments (",
            "Ask before downloading on mobile data: "
        };
        for (String prefix : prefixes) {
            if (value.startsWith(prefix)) {
                String[] translated = WORDS.get(prefix);
                if (translated != null) return translated[index] + value.substring(prefix.length());
            }
        }
        return value;
    }

    private static final class TrackedText {
        final CharSequence source;
        final CharSequence applied;
        TrackedText(CharSequence source, CharSequence applied) {
            this.source = source;
            this.applied = applied;
        }
    }

    /** Re-translates from the original phrase when the user changes languages. */
    private static CharSequence translateTracked(View view, int tagId, CharSequence current, Context context) {
        if (TextUtils.isEmpty(current)) return current;
        Object previous = view.getTag(tagId);
        CharSequence source = current;
        if (previous instanceof TrackedText) {
            TrackedText tracked = (TrackedText) previous;
            if (TextUtils.equals(current, tracked.applied)) source = tracked.source;
        }
        CharSequence translated = tr(context, source);
        view.setTag(tagId, new TrackedText(source, translated));
        return translated;
    }

    /** Applies translations to all visible text, hints and accessibility labels in an activity tree. */
    public static void translateTree(View root, Context context) {
        if (root == null || context == null) return;
        if (root instanceof TextView) {
            TextView text = (TextView) root;
            CharSequence current = text.getText();
            if (!TextUtils.isEmpty(current)) {
                CharSequence translated = translateTracked(text, R.id.locale_original_text, current, context);
                CharSequence shown = Ico.convert(text, translated);      // emoji -> our own vector icons
                if (shown != translated) {
                    Object tag = text.getTag(R.id.locale_original_text);
                    if (tag instanceof TrackedText) {
                        text.setTag(R.id.locale_original_text, new TrackedText(((TrackedText) tag).source, shown));
                    }
                }
                if (!TextUtils.equals(current, shown)) text.setText(shown);
            }
            if (text instanceof EditText) {
                CharSequence hint = text.getHint();
                if (!TextUtils.isEmpty(hint)) {
                    CharSequence translatedHint = translateTracked(text, R.id.locale_original_hint, hint, context);
                    if (!TextUtils.equals(hint, translatedHint)) text.setHint(translatedHint);
                }
            }
        }
        CharSequence description = root.getContentDescription();
        if (!TextUtils.isEmpty(description)) {
            CharSequence translatedDescription = translateTracked(root, R.id.locale_original_description, description, context);
            if (!TextUtils.equals(description, translatedDescription)) root.setContentDescription(translatedDescription);
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) translateTree(group.getChildAt(i), context);
        }
    }

    /** AlertDialog builder that localizes its title, message, and action labels. */
    public static class Builder extends AlertDialog.Builder {
        private final Context context;
        public Builder(Context context) { super(context); this.context = context; }
        @Override public Builder setTitle(CharSequence title) { super.setTitle(tr(context, title)); return this; }
        @Override public Builder setTitle(int titleId) { return setTitle(context.getText(titleId)); }
        @Override public Builder setMessage(CharSequence message) { super.setMessage(tr(context, message)); return this; }
        @Override public Builder setMessage(int messageId) { return setMessage(context.getText(messageId)); }
        @Override public Builder setPositiveButton(CharSequence text, android.content.DialogInterface.OnClickListener listener) { super.setPositiveButton(tr(context, text), listener); return this; }
        @Override public Builder setNegativeButton(CharSequence text, android.content.DialogInterface.OnClickListener listener) { super.setNegativeButton(tr(context, text), listener); return this; }
        @Override public Builder setNeutralButton(CharSequence text, android.content.DialogInterface.OnClickListener listener) { super.setNeutralButton(tr(context, text), listener); return this; }
        @Override public Builder setPositiveButton(int textId, android.content.DialogInterface.OnClickListener listener) { return setPositiveButton(context.getText(textId), listener); }
        @Override public Builder setNegativeButton(int textId, android.content.DialogInterface.OnClickListener listener) { return setNegativeButton(context.getText(textId), listener); }
        @Override public Builder setNeutralButton(int textId, android.content.DialogInterface.OnClickListener listener) { return setNeutralButton(context.getText(textId), listener); }
        @Override public Builder setItems(CharSequence[] items, android.content.DialogInterface.OnClickListener listener) {
            CharSequence[] translated = new CharSequence[items == null ? 0 : items.length];
            if (items != null) for (int i = 0; i < items.length; i++) translated[i] = tr(context, items[i]);
            super.setItems(translated, listener); return this;
        }
        @Override public Builder setView(View view) { LanguageManager.translateTree(view, context); super.setView(view); return this; }
    }
}
