package com.shield.services;

/** La contraseña es correcta, pero la cuenta tiene verificación en dos pasos y falta el código. */
public class CodigoDosPasosRequerido extends AuthException {
    public CodigoDosPasosRequerido() {
        super("Introduce el código de verificación");
    }
}
