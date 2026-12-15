package kg.bishkek.jolshare.repository;

import kg.bishkek.jolshare.domain.CorridorRoute;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CorridorRouteRepository extends JpaRepository<CorridorRoute, Long> {
    @EntityGraph(attributePaths = "driver")
    List<CorridorRoute> findByFreeSeatsGreaterThanOrderByDepartureTimeAsc(int freeSeats);
}
