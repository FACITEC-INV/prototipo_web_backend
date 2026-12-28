package py.edu.facitec.pinv01_267.pinv01_267_ws.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.SubscriptionDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Subscription;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.SubscriptionRepository;

@Service
@Transactional
public class SubscriptionService extends BaseService<Subscription, SubscriptionDto> {

  @Autowired
  private SubscriptionRepository subscriptionRepository;

  public SubscriptionService() {
    super(Subscription.class, SubscriptionDto.class);
  }

  public SubscriptionDto save(SubscriptionDto subscriptionDto) {
    Subscription saved = subscriptionRepository.save(convertToEntity(subscriptionDto));
    return convertToDto(saved);
  }

}
