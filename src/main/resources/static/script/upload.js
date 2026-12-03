// Avisa si el archivo elegido supera el tamaño permitido antes de enviarlo
$(function () {
    $("input[type='file'][data-max-size]").on("change", function () {
        var input = $(this);
        var maxSize = Number(input.attr("data-max-size"));
        var error = $("#" + input.attr("id") + "SizeError");
        var files = this.files;
        if (files && files.length > 0 && files[0].size > maxSize) {
            input.val("");
            error.text(input.attr("data-max-size-message"));
        } else {
            error.text("");
        }
    });
});
