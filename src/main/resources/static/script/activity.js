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

    $("#examCall").on("change", fillParts);
});
