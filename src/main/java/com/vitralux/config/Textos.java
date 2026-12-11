package com.vitralux.config;

import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

@Component("textos")
public class Textos {

    private final MessageSource mensajes;

    public Textos(MessageSource mensajes) {
        this.mensajes = mensajes;
    }

    public String traducir(Object valor, Locale idioma) {
        String texto = String.valueOf(valor);
        if (texto.startsWith("No hay existencias suficientes de ") && texto.endsWith(".")) {
            String material = texto.substring("No hay existencias suficientes de ".length(), texto.length() - 1);
            return mensajes.getMessage("stock.insufficient", new Object[]{material}, idioma);
        }
        if (texto.startsWith("Revisá el ") && texto.endsWith(" del proveedor.")) {
            return idioma.getLanguage().equals("en") ? "Check the supplier details." : texto;
        }
        return mensajes.getMessage(texto, null, texto, idioma);
    }
}
