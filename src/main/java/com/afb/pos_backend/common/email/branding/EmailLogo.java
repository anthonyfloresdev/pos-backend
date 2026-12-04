package com.afb.pos_backend.common.email.branding;

/**
 * Logo que se adjunta en línea a los correos (se referencia en las plantillas como cid:logoImage).
 */
public record EmailLogo(byte[] content, String contentType, String fileName) {

    public static final String CONTENT_ID = "logoImage";
}
