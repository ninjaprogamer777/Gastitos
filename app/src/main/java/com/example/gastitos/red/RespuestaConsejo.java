package com.example.gastitos.red;

// AAAAA Estructura JSON devuelta por https://api.adviceslip.com/advice
public class RespuestaConsejo {
    public Slip slip;

    public static class Slip {
        public int id;
        public String advice;
    }
}
