package py.edu.facitec.pinv01_267.pinv01_267_ws.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Subscription;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

  /**
   * Buscar las suscripciones por un término de búsqueda.
   *
   * @param term
   * @return {Suscipcion} Lista de suscripciones.
   */
  @Query("SELECT s FROM Subscription s WHERE " +
      "LOWER(s.name) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
      "LOWER(s.organization) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
      "LOWER(s.email) LIKE LOWER(CONCAT('%', :term, '%'))")
  List<Subscription> searchByTerm(@Param("term") String term);
}
