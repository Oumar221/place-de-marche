package sn.isep.marche.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import sn.isep.marche.modele.PaiementRefuseException;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.util.Journal;

public class PasserelleStripe implements PasserellePaiement {

    private static final String API = "https://api.stripe.com/v1/";
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern STATUT = Pattern.compile("\"status\"\\s*:\\s*\"([^\"]+)\"");

    private final String cle;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public PasserelleStripe(String cle) {
        if (cle == null || !cle.startsWith("sk_test_")) {
            throw new IllegalStateException("Clé Stripe de test (sk_test_...) manquante dans config.properties");
        }
        this.cle = cle;
    }

    @Override
    public String nom() {
        return "STRIPE_TEST";
    }

    @Override
    public String payer(long commandeId, BigDecimal montant) {
        String corps = "amount=" + montant.setScale(0, java.math.RoundingMode.HALF_UP).toPlainString()
                + "&currency=xof&confirm=true&payment_method=pm_card_visa"
                + "&automatic_payment_methods[enabled]=true&automatic_payment_methods[allow_redirects]=never"
                + "&description=" + URLEncoder.encode("Commande " + commandeId, StandardCharsets.UTF_8);
        String reponse = appeler("POST", "payment_intents", corps);
        String id = extraire(ID, reponse);
        if (id == null) {
            throw new PaiementRefuseException("Réponse Stripe invalide");
        }
        Journal.ecrire("PAIEMENT", "Stripe test : " + id + " commande " + commandeId);
        return id;
    }

    @Override
    public StatutPaiement verifierStatut(String transactionId) {
        String statut = extraire(STATUT, appeler("GET", "payment_intents/" + transactionId, null));
        if ("succeeded".equals(statut)) {
            return StatutPaiement.REUSSI;
        }
        return "processing".equals(statut) ? StatutPaiement.INITIE : StatutPaiement.ECHOUE;
    }

    @Override
    public boolean rembourser(String transactionId, BigDecimal montant) {
        String statut = extraire(STATUT, appeler("POST", "refunds", "payment_intent=" + transactionId));
        return "succeeded".equals(statut) || "pending".equals(statut);
    }

    private String appeler(String methode, String chemin, String corps) {
        HttpRequest.Builder requete = HttpRequest.newBuilder(URI.create(API + chemin))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + cle);
        if ("POST".equals(methode)) {
            requete.header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(corps));
        } else {
            requete.GET();
        }
        try {
            HttpResponse<String> reponse = client.send(requete.build(), HttpResponse.BodyHandlers.ofString());
            if (reponse.statusCode() >= 400) {
                throw new PaiementRefuseException("Paiement refusé par Stripe (code " + reponse.statusCode() + ")");
            }
            return reponse.body();
        } catch (IOException e) {
            throw new PaiementRefuseException("Passerelle de paiement injoignable : " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PaiementRefuseException("Paiement interrompu");
        }
    }

    private String extraire(Pattern motif, String texte) {
        Matcher m = motif.matcher(texte);
        return m.find() ? m.group(1) : null;
    }
}
