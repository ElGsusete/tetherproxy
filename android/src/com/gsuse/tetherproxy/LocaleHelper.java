package com.gsuse.tetherproxy;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

/** Gestiona el idioma: elección guardada o, en la primera apertura, el idioma del teléfono. */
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

    /** Devuelve el idioma guardado o, si aún no hay elección, el del sistema entre los soportados. */
    public static String getLang(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(ProxyService.PREFS, Context.MODE_PRIVATE);
        String code = prefs.getString(PREF_LANG, null);
        if (isSupported(code)) {
            return code;
        }
        String detected = detectSystemLang(context);
        prefs.edit().putString(PREF_LANG, detected).apply();
        return detected;
    }

    /** Inglés por defecto; español, francés, alemán y portugués si el móvil está en ese idioma. */
    public static String detectSystemLang(Context context) {
        Configuration config = context.getResources().getConfiguration();
        Locale locale = config.getLocales().isEmpty() ? Locale.getDefault() : config.getLocales().get(0);
        String language = locale == null ? "" : locale.getLanguage();
        return isSupported(language) ? language : DEFAULT_LANG;
    }

    public static Context wrap(Context base) {
        Locale locale = new Locale(getLang(base));
        Locale.setDefault(locale);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        return base.createConfigurationContext(config);
    }
}
