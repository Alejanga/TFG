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
            var totals = {};
            var calls = [];
            var itemCount = 0;
            $("tr.item-row").each(function () {
                var itemRow = $(this);
                var part = (itemRow.attr("data-part") || "").trim();
                if (name !== "" && part !== ""
                        && part.toLowerCase() === name.toLowerCase()) {
                    var call = (itemRow.attr("data-call") || "").trim();
                    if (!totals[call]) {
                        totals[call] = {
                            name: itemRow.attr("data-call-name") || call,
                            total: 0
                        };
                        calls.push(call);
                    }
                    totals[call].total += Number(itemRow.find(".item-weight").val()) || 0;
                    itemCount++;
                }
            });
            if (itemCount === 0) {
                element.text("Todavía no tiene actividades");
            } else if (calls.length === 1 && calls[0] === "ORDINARY") {
                element.text("Sus actividades suman "
                        + format(totals[calls[0]].total) + " %");
            } else {
                // En las extraordinarias, una línea por convocatoria
                element.empty().append($("<span class=\"d-block\">").text("Sus actividades suman:"));
                calls.forEach(function (call) {
                    element.append($("<span class=\"d-block\">").text(totals[call].name + ": "
                            + format(totals[call].total) + " %"));
                });
            }
        });
    }

    $("#criteriaForm").on("input change", "input, select", update);
    update();
});
