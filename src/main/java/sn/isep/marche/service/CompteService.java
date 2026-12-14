package sn.isep.marche.service;

import java.util.List;
import java.util.regex.Pattern;
import sn.isep.marche.dao.AdresseDao;
import sn.isep.marche.dao.AdresseDaoJdbc;
import sn.isep.marche.dao.UtilisateurDao;
import sn.isep.marche.dao.UtilisateurDaoJdbc;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.MotDePasse;

public class CompteService {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();
    private final AdresseDao adresseDao = new AdresseDaoJdbc();

    public Utilisateur inscrire(String nom, String email, String motDePasse, String telephone) {
        return creerCompte(nom, email, motDePasse, telephone, Role.CLIENT);
    }

    public Utilisateur creerCompte(String nom, String email, String motDePasse, String telephone, Role role) {
        if (nom == null || nom.isBlank()) {
            throw new DonneeInvalideException("nom", "Le nom est obligatoire");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new DonneeInvalideException("email", "Adresse e-mail invalide");
        }
        if (motDePasse == null || motDePasse.length() < 6) {
            throw new DonneeInvalideException("motDePasse", "Le mot de passe doit contenir au moins 6 caractères");
        }
        String emailPropre = email.trim().toLowerCase();
        return Transaction.executer(c -> {
            if (utilisateurDao.trouverParEmail(c, emailPropre) != null) {
                throw new DonneeInvalideException("email", "Cette adresse e-mail est déjà utilisée");
            }
            Utilisateur u = new Utilisateur();
            u.setNom(nom.trim());
            u.setEmail(emailPropre);
            u.setTelephone(telephone);
            u.setRole(role);
            u.setSel(MotDePasse.genererSel());
            u.setMotDePasse(MotDePasse.hacher(motDePasse, u.getSel()));
            utilisateurDao.ajouter(c, u);
            return u;
        });
    }

    public Utilisateur connecter(String email, String motDePasse) {
        if (email == null || email.isBlank()) {
            throw new DonneeInvalideException("email", "Saisissez votre e-mail");
        }
        if (motDePasse == null || motDePasse.isEmpty()) {
            throw new DonneeInvalideException("motDePasse", "Saisissez votre mot de passe");
        }
        Utilisateur u = Transaction.lire(c -> utilisateurDao.trouverParEmail(c, email.trim().toLowerCase()));
        if (u == null || !MotDePasse.verifier(motDePasse, u.getSel(), u.getMotDePasse())) {
            throw new DonneeInvalideException("motDePasse", "E-mail ou mot de passe incorrect");
        }
        Session.ouvrir(u);
        return u;
    }

    public void deconnecter() {
        Session.fermer();
    }

    public Utilisateur rafraichir() {
        Utilisateur u = Session.exiger();
        Utilisateur frais = Transaction.lire(c -> utilisateurDao.trouverParId(c, u.getId()));
        Session.ouvrir(frais);
        return frais;
    }

    public Adresse ajouterAdresse(String libelle, String rue, String ville, String pays, String telephone, boolean parDefaut) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        if (libelle == null || libelle.isBlank()) {
            throw new DonneeInvalideException("libelle", "Donnez un nom à l'adresse (ex. Maison)");
        }
        if (rue == null || rue.isBlank()) {
            throw new DonneeInvalideException("rue", "La rue est obligatoire");
        }
        if (ville == null || ville.isBlank()) {
            throw new DonneeInvalideException("ville", "La ville est obligatoire");
        }
        return Transaction.executer(c -> {
            List<Adresse> existantes = adresseDao.listerParUtilisateur(c, u.getId());
            boolean defaut = parDefaut || existantes.isEmpty();
            if (defaut) {
                adresseDao.retirerDefaut(c, u.getId());
            }
            Adresse a = new Adresse();
            a.setUtilisateurId(u.getId());
            a.setLibelle(libelle.trim());
            a.setRue(rue.trim());
            a.setVille(ville.trim());
            a.setPays(pays == null || pays.isBlank() ? "Sénégal" : pays.trim());
            a.setTelephone(telephone);
            a.setParDefaut(defaut);
            adresseDao.ajouter(c, a);
            return a;
        });
    }

    public List<Adresse> mesAdresses() {
        Utilisateur u = Session.exiger(Role.CLIENT);
        return Transaction.lire(c -> adresseDao.listerParUtilisateur(c, u.getId()));
    }

    public void definirAdresseParDefaut(long adresseId) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        Transaction.executer(c -> {
            Adresse a = adresseDao.trouverParId(c, adresseId);
            if (a == null || !a.getUtilisateurId().equals(u.getId())) {
                throw new DonneeInvalideException("Adresse introuvable");
            }
            adresseDao.retirerDefaut(c, u.getId());
            adresseDao.definirDefaut(c, adresseId);
            return null;
        });
    }
}
