package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.SubscriptionDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.exception.EntityNotFoundException;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Subscription;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.SubscriptionRepository;

@Service
@Transactional
public class SubscriptionAdminService extends BaseService<Subscription, SubscriptionDto> {

  @Autowired
  private SubscriptionRepository subscriptionRepository;

  public SubscriptionAdminService() {
    super(Subscription.class, SubscriptionDto.class);
  }

  public SubscriptionDto save(SubscriptionDto subscriptionDto) {
    Subscription saved = subscriptionRepository.save(convertToEntity(subscriptionDto));
    return convertToDto(saved);
  }

  public List<SubscriptionDto> findAll() {
    List<Subscription> subscriptions = subscriptionRepository.findAll();
    return subscriptions.stream().map(this::convertToDto).collect(Collectors.toList());
  }

  public SubscriptionDto getById(Long id) {
    Subscription subscription = subscriptionRepository.findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Suscripcion no registrada - id: " + id));
    return convertToDto(subscription);
  }

  public List<SubscriptionDto> search(String term) {
    List<Subscription> subscriptions = subscriptionRepository.searchByTerm(term);
    return subscriptions.stream().map(this::convertToDto).collect(Collectors.toList());
  }

  public boolean delete(Long id) {
    try {
      subscriptionRepository.deleteById(id);
      return true;
    } catch (Exception e) {
      throw new Error("Error al elimanar la suscripcion - id:" + id);
    }
  }

}
