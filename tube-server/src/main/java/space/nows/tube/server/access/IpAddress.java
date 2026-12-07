package space.nows.tube.server.access;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Optional;
import java.util.regex.Pattern;

public final class IpAddress {

    private static final Pattern IPV4_LITERAL = Pattern.compile("[0-9]{1,3}(\\.[0-9]{1,3}){3}");
    private static final Pattern IPV6_LITERAL = Pattern.compile("[0-9a-fA-F:.]+");
    private static final Pattern SCOPE_ID = Pattern.compile("[A-Za-z0-9_.-]+");

    private IpAddress() {
    }

    public static boolean looksLikeLiteral(String value) {
        return value.indexOf(':') >= 0 || IPV4_LITERAL.matcher(value).matches();
    }

    public static String normalize(String value) {
        return value.indexOf(':') >= 0 ? normalizeIpv6(value) : normalizeIpv4(value);
    }

    public static String normalize(InetAddress address) {
        return normalize(address.getHostAddress());
    }

    public static Optional<String> tryNormalize(String value) {
        try {
            return Optional.of(normalize(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private static String normalizeIpv4(String value) {
        String[] parts = value.split("\\.", -1);
        if (parts.length != 4) {
            throw invalid(value);
        }

        int[] octets = new int[4];
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty() || part.length() > 3 || !part.chars().allMatch(character -> character >= '0' && character <= '9')) {
                throw invalid(value);
            }
            octets[i] = Integer.parseInt(part);
            if (octets[i] > 255) {
                throw invalid(value);
            }
        }
        return octets[0] + "." + octets[1] + "." + octets[2] + "." + octets[3];
    }

    private static String normalizeIpv6(String value) {
        String address = value;
        int scopeIndex = address.indexOf('%');
        if (scopeIndex >= 0) {
            // Scope identifiers are local interface metadata, not part of the address ban key.
            String scope = address.substring(scopeIndex + 1);
            if (scope.isEmpty() || address.indexOf('%', scopeIndex + 1) >= 0 || !SCOPE_ID.matcher(scope).matches()) {
                throw invalid(value);
            }
            address = address.substring(0, scopeIndex);
        }
        if (!IPV6_LITERAL.matcher(address).matches()) {
            throw invalid(value);
        }

        try {
            return InetAddress.getByName(address).getHostAddress();
        } catch (UnknownHostException exception) {
            throw new IllegalArgumentException("Invalid IP address: " + value, exception);
        }
    }

    private static IllegalArgumentException invalid(String value) {
        return new IllegalArgumentException("Invalid IP address: " + value);
    }
}
