# Shelfcheck restart recovery

On November 22, 2026, a committed checklist update survived a WildFly restart on Railway. The test used CPSC recall `11071`, Fidlock Hermetic Dry Bags, from Shelfcheck’s PostgreSQL database.

WildFly started with delivery disabled for `ChecklistWorker`. The verification code read the original recall, sent a persistent JMS message, and committed the send. Railway then restarted the same deployment. WildFly inspected the queue before re-enabling delivery.

| Time (UTC) | Evidence |
| --- | --- |
| `14:07:49.836` | PostgreSQL returned recall `11071`. |
| `14:07:53.889` | Artemis held one committed message while delivery was stopped. Its JMS ID was `ID:19f7217f-e67e-11f1-925f-a2aa59cfcc60`. |
| `14:08:58.098` | After the restart, Artemis still held exactly one message with the same JMS ID. Delivery was still stopped. |
| `14:08:59.828` | WildFly logged `WFLYEJB0475: MDB delivery started: ROOT,ChecklistWorker`. |
| `14:09:00.219` | The worker logged `Checklist received recall 11071 (unchanged)`. |
| `14:09:10.493` | The queue depth was zero. |

The JVM start time changed from `14:07:16.330` to `14:08:25.523` UTC. The startup import queued zero updates after the restart, so the pending message came from the broker’s PostgreSQL journal. The dashboard and weekly checklist each returned one entry for recall `11071` after delivery resumed.

[Live checklist](https://shelfcheck-production-372999f7.up.railway.app/checklist)
