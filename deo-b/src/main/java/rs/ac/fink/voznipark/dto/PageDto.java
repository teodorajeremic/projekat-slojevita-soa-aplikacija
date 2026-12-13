package rs.ac.fink.voznipark.dto;

import java.util.List;

// jedna stranica liste, isti JSON kao u delu A
public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
}
