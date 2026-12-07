package com.sentinelabank.service;

import com.sentinelabank.exception.RegraNegocioException;

public final class DocumentoUtil {

    private DocumentoUtil(){

    }

    public static String normalizarEValidar(String documento){
        String digitos = documento == null ? "" : documento.replaceAll("\\D", "");

        boolean valido = switch (digitos.length()){
            case 11 -> cpfValido(digitos);
            case 14 -> cnpjValido(digitos);
            default -> false;
        };

        if (!valido){
            throw new RegraNegocioException("Documento inválido. Informe um CPF ou CNPJ válido. ");
        }
        return digitos;
    }

    static  boolean cpfValido(String cpf){
        if(cpf.chars().distinct().count() == 1) return false;

        return digitoCpf(cpf, 9, 10) == cpf.charAt(9) - '0' && digitoCpf(cpf, 10, 11) == cpf.charAt(10) - '0';
    }

    //calcula um dígito verificador do cpf.
    //tamanho = qnt dígitos entram na conta pesoInicial = 10  no 1° dígito, 11 no 2°.
    private  static int digitoCpf(String cpf, int tamanho, int pesoInicial){
        int soma = 0;
        for (int i = 0; i < tamanho; i++){

            soma += (cpf.charAt(i) - '0') * (pesoInicial - i);
        }
        int resto = (soma * 10 ) % 11;
        return resto == 10 ? 0 : resto;
    }

    static boolean cnpjValido(String cnpj){
        if (cnpj.chars().distinct().count() ==1) return false;

        int[] pesos1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] pesos2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

        return digitoCnpj(cnpj, pesos1) == cnpj.charAt(12) - '0' && digitoCnpj(cnpj, pesos2) == cnpj.charAt(13) - '0';

    }

    private static  int digitoCnpj(String cnpj, int[] pesos){
        int soma = 0;
        for (int i = 0; i < pesos.length; i++){
            soma += (cnpj.charAt(i) - '0') * pesos [i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

}
