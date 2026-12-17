package app.service;

import app.repository.NotificationRepository;
import org.springframework.stereotype.Component;

@Component
public class Notifications {

  private final NotificationRepository repository;

  public Notifications(NotificationRepository repository) {
    this.repository = repository;
  }

  public void send(Object id, String message) {
    repository.send(id, message);
  }
}
