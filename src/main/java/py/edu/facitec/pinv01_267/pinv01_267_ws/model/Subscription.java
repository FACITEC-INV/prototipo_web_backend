package py.edu.facitec.pinv01_267.pinv01_267_ws.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "subscriptions")
public class Subscription {
  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "subscriptions_seq")
  @SequenceGenerator(name = "subscriptions_seq", sequenceName = "subscriptions_seq", allocationSize = 1)
  private long id;
  @Column(nullable = false, unique = true)
  private String name;
  @Column(nullable = false, unique = true)
  private String email;
  private String organization;
// TODO: Agregar estado
}
