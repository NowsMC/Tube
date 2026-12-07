package space.nows.tube.server.plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class ReleaseNumber {

    private ReleaseNumber() {
    }

    static boolean atLeast(String actual, String required) {
        Optional<List<Long>> parsedHave = parts(actual);
        Optional<List<Long>> parsedNeed = parts(required);
        if (parsedHave.isEmpty() || parsedNeed.isEmpty()) {
            return false;
        }
        List<Long> have = parsedHave.get();
        List<Long> need = parsedNeed.get();
        for (int i = 0; i < Math.max(have.size(), need.size()); i++) {
            long a = i < have.size() ? have.get(i) : 0;
            long b = i < need.size() ? need.get(i) : 0;
            if (a != b) {
                return a > b;
            }
        }
        return true;
    }

    private static Optional<List<Long>> parts(String version) {
        if (version == null || version.isBlank()) {
            return Optional.empty();
        }
        int end = version.indexOf('-');
        if (end == version.length() - 1) {
            return Optional.empty();
        }
        String[] components = (end < 0 ? version : version.substring(0, end)).split("\\.", -1);
        List<Long> parts = new ArrayList<>(components.length);
        for (String part : components) {
            if (part.isEmpty() || !part.chars().allMatch(character -> character >= '0' && character <= '9')) {
                return Optional.empty();
            }
            try {
                parts.add(Long.parseLong(part.strip()));
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }
        return Optional.of(parts);
    }
}
