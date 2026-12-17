package app.service;

import app.repository.HealthRepository;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class HealthService {

  private final HealthRepository repository;

  public HealthService(HealthRepository repository) {
    this.repository = repository;
  }

  public Object health() {
    var ready = repository.activeAdminCount();
    if (
      ready == null || ready == 0
    ) throw new org.springframework.web.server.ResponseStatusException(
      HttpStatus.SERVICE_UNAVAILABLE
    );
    return Map.of("ready", 1);
  }
}
