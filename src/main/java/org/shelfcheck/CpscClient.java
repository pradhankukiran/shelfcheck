package org.shelfcheck;

import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonString;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class CpscClient {
    private static final String FEED = "https://www.saferproducts.gov/RestWebServices/Recall";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    List<RecallNotice> fetchSince(LocalDate from) throws IOException, InterruptedException {
        return fetch("&RecallDateStart=" + from);
    }

    List<RecallNotice> fetchArchive(LocalDate from, LocalDate until) throws IOException, InterruptedException {
        return fetch("&RecallDateStart=" + from + "&RecallDateEnd=" + until).stream()
                .filter(notice -> !notice.recallDate().isBefore(from) && notice.recallDate().isBefore(until))
                .toList();
    }

    private List<RecallNotice> fetch(String dateFilter) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(FEED + "?format=json" + dateFilter))
                .header("Accept", "application/json")
                .header("User-Agent", "Shelfcheck/1.0")
                .timeout(Duration.ofSeconds(30))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("CPSC recall API returned HTTP " + response.statusCode());
        }

        try (JsonReader reader = Json.createReader(new StringReader(response.body()))) {
            return reader.readArray().getValuesAs(JsonObject.class).stream().map(CpscClient::toNotice).toList();
        }
    }

    private static RecallNotice toNotice(JsonObject item) {
        JsonNumber id = item.getJsonNumber("RecallID");
        LocalDate recallDate = date(text(item, "RecallDate"));
        String lastPublishDate = text(item, "LastPublishDate");
        String image = entries(item, "Images")
                .map(value -> officialUrl(text(value, "URL")))
                .filter(value -> !value.isEmpty())
                .findFirst().orElse("");
        String products = entries(item, "Products")
                .map(value -> Stream.of(text(value, "Name"), text(value, "Model"))
                        .filter(part -> !part.isEmpty()).distinct().collect(Collectors.joining(" · ")))
                .filter(value -> !value.isEmpty()).distinct().collect(Collectors.joining(", "));
        String category = entries(item, "Products").map(value -> text(value, "Type"))
                .filter(value -> !value.isEmpty()).findFirst().orElse("Other products");
        String companies = Stream.of("Manufacturers", "Importers", "Distributors")
                .flatMap(key -> entries(item, key)).map(value -> text(value, "Name"))
                .filter(value -> !value.isEmpty()).distinct().collect(Collectors.joining(", "));
        return new RecallNotice(id.longValueExact(), recallDate,
                lastPublishDate.isEmpty() ? recallDate : date(lastPublishDate),
                text(item, "Title"), text(item, "Description"), products, companies, category,
                labels(item, "Hazards", "Name"), labels(item, "RemedyOptions", "Option"),
                officialUrl(text(item, "URL")), image);
    }

    private static String labels(JsonObject object, String key, String field) {
        return entries(object, key).map(value -> text(value, field))
                .filter(value -> !value.isEmpty()).distinct().collect(Collectors.joining(", "));
    }

    private static Stream<JsonObject> entries(JsonObject object, String key) {
        return object.get(key) instanceof JsonArray values
                ? values.stream().filter(JsonObject.class::isInstance).map(JsonObject.class::cast)
                : Stream.empty();
    }

    private static String text(JsonObject object, String key) {
        return object.get(key) instanceof JsonString value ? value.getString().strip() : "";
    }

    private static LocalDate date(String value) {
        return LocalDate.parse(value.split("T", 2)[0]);
    }

    private static String officialUrl(String value) {
        try {
            URI uri = URI.create(value);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
                return "";
            }
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            return host.equals("cpsc.gov") || host.endsWith(".cpsc.gov")
                    || host.equals("saferproducts.gov") || host.endsWith(".saferproducts.gov")
                    ? uri.toASCIIString() : "";
        } catch (IllegalArgumentException invalidUrl) {
            return "";
        }
    }
}
