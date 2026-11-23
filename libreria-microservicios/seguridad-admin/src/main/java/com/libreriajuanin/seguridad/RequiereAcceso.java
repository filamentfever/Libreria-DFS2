package com.libreriajuanin.seguridad;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiereAcceso {
    Tipo value() default Tipo.ADMIN;

    enum Tipo { ADMIN, STOCK_INTERNO }
}
