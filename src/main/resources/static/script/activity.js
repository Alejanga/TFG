// Cambia las partes disponibles al cambiar la convocatoria
$(function () {
    function fillParts() {
        var select = $("#part");
        var parts = partsByCall[$("#examCall").val()] || [];
        var current = select.val();
        select.empty();
        select.append($("<option></option>").attr("value", "").text("Elige una parte"));
        $.each(parts, function (index, name) {
            select.append($("<option></option>").attr("value", name).text(name));
        });
        if (current && parts.indexOf(current) !== -1) {
            select.val(current);
        }
    }

    // Los textos de la fecha y la hora dependen del tipo de actividad
    function fillDateLabels() {
        var type = $("#type").val();
        if (type === "EXAM") {
            $("#dateLabel").text("Fecha del examen");
            $("#timeLabel").text("Hora del examen");
        } else if (type === "OTHER") {
            $("#dateLabel").text("Fecha de entrega");
            $("#timeLabel").text("Hora límite de entrega");
        } else {
            $("#dateLabel").text("Fecha");
            $("#timeLabel").text("Hora");
        }
    }

    $("#examCall").on("change", fillParts);
    $("#type").on("change", fillDateLabels);
});
