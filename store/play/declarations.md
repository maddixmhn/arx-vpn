# Play submission worksheet

| Field | Draft answer |
| --- | --- |
| Core purpose | VPN client. The user selects an endpoint and starts or stops routing. |
| VpnService | Required to receive device packets through Android's virtual interface and forward them to the selected endpoint. |
| Foreground service | Special use. An active tunnel must continue while other apps are in front. Stopping the service interrupts routing. The notification shows connection state. |
| Package visibility | Launcher activities for per-app routing. No unrestricted package query. |
| Updates | Google Play distribution. No installer permission. |
| Account | No app account or account deletion flow. |
| Data safety | Connection settings are stored locally. Requests expose IP addresses to endpoints, subscription hosts and update or catalog hosts. Probes contact test destinations. Operators may observe destinations and unencrypted content. No advertising or analytics SDK is included in the normal Play or full releases. The separate internal Analytics QA package is not for Play submission. |

Before submission, verify the release bundle and bundled engines, document retention by each service, provide the public privacy policy and record the consent, connection, notification and disconnect flow. Do not attest to encryption for every endpoint while plain proxy modes remain available. Confirm that the Play edition qualifies before submission.
