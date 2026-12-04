package com.afb.pos_backend.common.constant;

public class MessageConstant {

    // Message for exceptions
    public static final String BAD_REQUEST_ERROR = "El campo %s es obligatorio.";
    public static final String NOT_FOUND_ERROR = "El %s no ha sido encontrado.";
    public static final String DUPLICATE_RESOURCE_ERROR = "El %s ya está en uso.";
    public static final String AUTHENTICATION_ERROR = "Las credenciales de autenticación inválidas.";
    public static final String FORBIDDEN_ERROR = "Acceso denegado. No tienes los permisos necesarios para realizar esta acción";

    // Customs errors
    public static final String BAD_REQUEST_TYPE_ITEM = "El tipo de artículo %s no es permitido.";
    public static final String AMOUNT_GREATER_THAN_ZERO_ERROR = "El total y el monto de cada detalle deben ser mayores a 0. Para registrar algo sin cobro use el método de pago Canje.";

    // Message error send email
    public static final String ERROR_MESSAGE_SEND_HTML_EMAIL = "Error al intentar enviar el correo para {}: {}";
    public static final String ERROR_MESSAGE_SEND_HTML_EMAIL_WITH_LOGO = "Error al intentar enviar el correo con logo para {}: {}";

    // Message success send email
    public static final String SUCCESS_SENDGRID_MESSAGE_SEND_HTML_EMAIL = "Correo con contenido html enviado correctamente. Status Code: {}, response: {}, header: {}";
    public static final String SUCCESS_SENDGRID_MESSAGE_SEND_HTML_EMAIL_WITH_LOGO = "Correo con contenido html y logo enviado correctamente.Status Code: {}, response: {}, header: {}";

    public static final String SUCCESS_AWS_SES_MESSAGE_SEND_HTML_EMAIL = "Correo con contenido html enviado correctamente a {}.";
    public static final String SUCCESS_AWS_SES_MESSAGE_SEND_HTML_EMAIL_WITH_LOGO = "Correo con contenido html y logo enviado correctamente a {}.";

    public static final String SUCCESS_SMTP_MESSAGE_SEND_HTML_EMAIL = "Correo con contenido html enviado correctamente via SMTP a {}.";
    public static final String SUCCESS_SMTP_MESSAGE_SEND_HTML_EMAIL_WITH_LOGO = "Correo con contenido html y logo enviado correctamente via SMTP a {}.";

    public static final String NO_STOCK_ERROR_MESSAGE = "No hay inventario suficiente para el producto \"%s\".";

    // Expenses
    public static final String EXPENSE_AMOUNT_GREATER_THAN_ZERO_ERROR = "El monto del gasto debe ser mayor a 0.";
    public static final String EXPENSE_ALREADY_ANNULLED_ERROR = "El gasto ya está anulado.";
    public static final String EXPENSE_ITEM_NOT_PRODUCT_ERROR = "El artículo \"%s\" no es un producto. Solo los productos tienen inventario.";
    public static final String EXPENSE_ITEM_WITHOUT_INVENTORY_ERROR = "El producto \"%s\" no tiene inventario registrado.";
    public static final String EXPENSE_ANNUL_STOCK_ERROR = "No se puede anular el gasto: el stock actual de \"%s\" es menor a la cantidad comprada.";
    public static final String EXPENSE_CATEGORY_NOT_EDITABLE_ERROR = "Solo un administrador puede modificar las categorías predeterminadas.";
    public static final String EXPENSE_EXCHANGE_METHOD_ERROR = "El método de pago Canje no aplica a los gastos.";
    public static final String INVALID_PARAMETER_ERROR = "El campo %s no tiene un formato válido.";
    public static final String DATE_RANGE_ERROR = "La fecha inicial no puede ser posterior a la fecha final.";
    public static final String PASSWORD_LENGTH_ERROR = "La contraseña debe tener al menos %d caracteres.";
    public static final String COMPLETE_NAME_LENGTH_ERROR = "El nombre completo no puede tener más de %d caracteres.";


}
