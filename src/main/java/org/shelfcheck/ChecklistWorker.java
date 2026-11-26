package org.shelfcheck;

import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.EJB;
import jakarta.ejb.EJBException;
import jakarta.ejb.MessageDriven;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;

import java.util.logging.Logger;

@MessageDriven(activationConfig = {
        @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = "java:/jms/queue/ShelfcheckRecallUpdates"),
        @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Queue"),
        @ActivationConfigProperty(propertyName = "maxSession", propertyValue = "2")
})
public class ChecklistWorker implements MessageListener {
    private static final Logger LOGGER = Logger.getLogger(ChecklistWorker.class.getName());

    @EJB
    private ChecklistStore checklist;

    @Override
    public void onMessage(Message message) {
        try {
            long id = Long.parseLong(message.getBody(String.class));
            boolean updated = checklist.update(id);
            LOGGER.info(() -> "Checklist received recall " + id + (updated ? " (updated)" : " (unchanged)"));
        } catch (JMSException | NumberFormatException failure) {
            throw new EJBException("Invalid recall update message", failure);
        }
    }
}
