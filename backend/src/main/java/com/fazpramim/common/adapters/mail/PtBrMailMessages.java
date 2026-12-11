package com.fazpramim.common.adapters.mail;

public final class PtBrMailMessages {
    private PtBrMailMessages() { }
    public static String confirmationSubject() { return "Confirme seu email no Faz Pra Mim"; }
    public static String confirmationBody(String url) { return "Para confirmar seu email, acesse: " + url; }
    public static String resetSubject() { return "Redefina sua senha no Faz Pra Mim"; }
    public static String resetBody(String url) { return "Para redefinir sua senha, acesse: " + url; }
    public static String emailChangeSubject() { return "Confirme seu novo email no Faz Pra Mim"; }
    public static String emailChangeBody(String url) { return "Para confirmar seu novo email, acesse: " + url; }
}
