package app.util;

import java.util.Locale;

/** Los emails se comparan sin distinguir mayúsculas: "Vale@Gmail.com" y "vale@gmail.com" son el mismo. */
public final class Emails {

    private Emails() {}

    /** Sin espacios y en minúsculas; null queda null. */
    public static String normalizar(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
