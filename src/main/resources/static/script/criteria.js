// Resume los pesos de las partes y de las actividades mientras se editan los criterios
$(function () {
    function format(value) {
        var rounded = Math.round(value * 100) / 100;
        return String(rounded).replace(".", ",");
    }

    function update() {
        var names = {};
        var partsTotal = 0;
        $("tr.part-row").each(function () {
            var row = $(this);
            var part = Number(row.attr("data-part"));
            var name = row.find(".part-name").val() || "";
            name = name.trim();
            names[part] = name;
            if (name !== "") {
                partsTotal += Number(row.find(".part-weight").val()) || 0;
            }
        });
        $("#partsSum").text("Las partes suman " + format(partsTotal) + " %");

        $("select.item-part option.part-option").each(function () {
            var option = $(this);
            var part = Number(option.attr("data-part"));
            option.text(names[part] ? names[part] : "Parte " + part);
        });

        $(".part-sum").each(function () {
            var element = $(this);
            var part = Number(element.attr("data-part"));
            var itemsTotal = 0;
            $("tr.item-row").each(function () {
                var row = $(this);
                var selected = row.find("select.item-part").val();
                if (selected !== "" && Number(selected) === part) {
                    itemsTotal += Number(row.find(".item-weight").val()) || 0;
                }
            });
            element.text("Sus actividades suman " + format(itemsTotal) + " %");
        });
    }

    $("#criteriaForm").on("input change", "input, select", update);
    update();
});
