// Resume los pesos de las partes y de las actividades mientras se editan los criterios
$(function () {
    function format(value) {
        var rounded = Math.round(value * 100) / 100;
        return String(rounded).replace(".", ",");
    }

    function update() {
        var partsTotal = 0;
        $("tr.part-row").each(function () {
            var row = $(this);
            var name = (row.find(".part-name").val() || "").trim();
            if (name !== "") {
                partsTotal += Number(row.find(".part-weight").val()) || 0;
            }
        });
        $("#partsSum").text("Las partes suman " + format(partsTotal) + " %");

        $(".part-sum").each(function () {
            var element = $(this);
            var row = element.closest("tr.part-row");
            var original = (row.attr("data-original") || "").trim();
            var current = (row.find(".part-name").val() || "").trim();
            var name = original !== "" ? original : current;
            var itemsTotal = 0;
            var itemCount = 0;
            $("tr.item-row").each(function () {
                var itemRow = $(this);
                var part = (itemRow.attr("data-part") || "").trim();
                if (name !== "" && part !== ""
                        && part.toLowerCase() === name.toLowerCase()) {
                    itemCount++;
                    itemsTotal += Number(itemRow.find(".item-weight").val()) || 0;
                }
            });
            if (itemCount === 0) {
                element.text("Todavía no tiene actividades");
            } else {
                element.text("Sus actividades suman " + format(itemsTotal) + " %");
            }
        });
    }

    $("#criteriaForm").on("input change", "input, select", update);
    update();
});
