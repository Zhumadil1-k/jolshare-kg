package kg.bishkek.jolshare.repository;

import kg.bishkek.jolshare.domain.SeatReservation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SeatReservationRepository extends JpaRepository<SeatReservation, Long> {
    @EntityGraph(attributePaths = {"route", "route.driver"})
    List<SeatReservation> findTop8ByOrderByReservedAtDesc();

    @Query("select coalesce(sum(r.savedCo2Grams), 0) from SeatReservation r")
    long totalSavedCo2Grams();

    @Query("select coalesce(sum(r.platformRevenueSom), 0) from SeatReservation r")
    long totalPlatformRevenueSom();
}
