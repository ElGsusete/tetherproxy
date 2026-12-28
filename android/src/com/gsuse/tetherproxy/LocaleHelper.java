package com.gsuse.tetherproxy;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** Gestiona el idioma elegido por el usuario (por defecto ingles). */
public final class LocaleHelper {

    public static final String PREF_LANG = "lang";
    public static final String DEFAULT_LANG = "en";
    public static final String[] SUPPORTED = {"en", "es", "fr", "de", "pt"};

    private LocaleHelper() {
    }

    public static boolean isSupported(String code) {
        if (code == null) {
            return false;
        }
        for (String s : SUPPORTED) {
            if (s.equals(code)) {
                return true;
            }
        }
        return false;
    }

    public static String getLang(Context context) {
        String code = context.getSharedPreferences(ProxyService.PREFS, Context.MODE_PRIVATE)
                .getString(PREF_LANG, DEFAULT_LANG);
        return isSupported(code) ? code : DEFAULT_LANG;
    }

    public static Context wrap(Context base) {
        Locale locale = new Locale(getLang(base));
        Locale.setDefault(locale);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        return base.createConfigurationContext(config);
    }
}
