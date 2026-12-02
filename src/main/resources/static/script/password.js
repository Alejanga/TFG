// Genera contraseñas y ayuda a copiarlas en los formularios de contraseña
$(function () {
    // Sin caracteres que se confunden al leerlos: 0, O, o, 1, l, I
    var UPPERCASE = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    var LOWERCASE = "abcdefghijkmnpqrstuvwxyz";
    var DIGITS = "23456789";
    var ALL = UPPERCASE + LOWERCASE + DIGITS;
    var LENGTH = 16;

    function randomPassword() {
        var values = new Uint32Array(LENGTH);
        window.crypto.getRandomValues(values);
        var password = "";
        for (var i = 0; i < LENGTH; i++) {
            password += ALL.charAt(values[i] % ALL.length);
        }
        return password;
    }

    // Se repite hasta que tenga al menos una mayúscula, una minúscula y un número
    function generatePassword() {
        var password = randomPassword();
        while (!/[A-Z]/.test(password) || !/[a-z]/.test(password) || !/[0-9]/.test(password)) {
            password = randomPassword();
        }
        return password;
    }

    function selectPassword() {
        var field = document.getElementById("password");
        field.focus();
        field.select();
    }

    $("#generatePassword").on("click", function () {
        var password = generatePassword();
        $("#password").val(password);
        $("#passwordConfirm").val(password);
        // Se muestran en claro para poder copiarlos
        $("#password, #passwordConfirm").attr("type", "text");
        $("#togglePassword").text("Ocultar");
        $("#generatedPasswordHelp").show();
    });

    $("#copyPassword").on("click", function () {
        var button = $(this);
        var password = document.getElementById("password").value;
        if (!navigator.clipboard) {
            selectPassword();
            return;
        }
        navigator.clipboard.writeText(password).then(function () {
            button.text("Copiada");
            window.setTimeout(function () {
                button.text("Copiar");
            }, 2000);
        }).catch(function () {
            // Si el navegador no deja copiar, se selecciona para copiar a mano
            selectPassword();
        });
    });

    $("#togglePassword").on("click", function () {
        var button = $(this);
        if ($("#password").attr("type") === "password") {
            $("#password, #passwordConfirm").attr("type", "text");
            button.text("Ocultar");
        } else {
            $("#password, #passwordConfirm").attr("type", "password");
            button.text("Mostrar");
        }
    });
});
