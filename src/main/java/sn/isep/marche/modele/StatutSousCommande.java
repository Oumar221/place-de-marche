package sn.isep.marche.modele;

public enum StatutSousCommande {
    EN_ATTENTE, PAYEE, EN_PREPARATION, EXPEDIEE, LIVREE, ANNULEE;

    public boolean peutPasserA(StatutSousCommande suivant) {
        if (suivant == ANNULEE) {
            return this == EN_ATTENTE || this == PAYEE || this == EN_PREPARATION;
        }
        if (this == ANNULEE || this == LIVREE) {
            return false;
        }
        return suivant.ordinal() == this.ordinal() + 1;
    }
}
