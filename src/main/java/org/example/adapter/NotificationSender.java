package org.example.adapter;

public interface NotificationSender {

    void send(String message);

    // Old System (Adaptee)
    class OldEmailSystem {

        public void sendEmail(String message) {
            System.out.println("Email: " + message);
        }
    }

    // Adapter
    class EmailAdapter implements NotificationSender {

        private OldEmailSystem email;

        public EmailAdapter(OldEmailSystem email) {
            this.email = email;
        }

        public void send(String message) {
            email.sendEmail(message);
        }
    }
}