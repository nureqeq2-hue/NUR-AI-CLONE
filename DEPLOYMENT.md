# NUR AI CLONE — deployment checklist

This app is source code plus a webhook server. It is not online merely because it is on GitHub.

## 1. Choose a public HTTPS Node.js host

Create a Node.js web service from this GitHub repository, or deploy the included Dockerfile. The host must keep a public HTTPS endpoint reachable by Meta. Check the host's current free-tier limits, sleep behaviour, bandwidth limits, and terms before relying on it. A free tier may sleep or stop and therefore may not provide reliable instant replies.

Set the start command to:

```sh
npm start
```

The health check path is:

```
/health
```

## 2. Add server environment variables in the hosting dashboard

Use the variable names from `.env.example`. Add real values only in the host's secret/environment-variable settings:

- `VERIFY_TOKEN`: create a long random value and use the same value in Meta webhook verification.
- `META_APP_SECRET`: the App Secret from your own Meta developer app.
- `PAGE_ACCESS_TOKEN`: a Page access token issued for the Facebook Page you administer.
- `GEMINI_API_KEY`: a key from your own AI provider account.
- `GEMINI_MODEL`: a model currently available to your provider account.
- `META_GRAPH_VERSION`: a Graph API version currently supported by your Meta app.

Never paste these secrets into chat, commit them to GitHub, put them in a README, or share screenshots that show them.

## 3. Configure Meta Messenger

Using an account that administers the Facebook Page:

1. Create or select a Meta developer app and add the Messenger product.
2. Connect the Facebook Page and obtain the Page access token through Meta's official dashboard.
3. Set the webhook callback URL to `https://YOUR-HOST/webhook`.
4. Enter the same `VERIFY_TOKEN` value configured on the host.
5. Subscribe the Page to the required messaging webhook events, including messages.
6. Complete any app review, business verification, permission, and access requirements Meta currently requires before public use.

The webhook validates Meta's `X-Hub-Signature-256` signature using `META_APP_SECRET`. Do not disable this check.

## 4. Test safely

- Open `https://YOUR-HOST/health`; expect JSON with status `ok`.
- Complete Meta's webhook verification.
- Test with a Page and test account you control.
- Confirm the reply clearly identifies itself as AI.
- Confirm the Page is permitted to reply under Meta's messaging rules and applicable messaging window.

## Important limitations

- This integration is for a Facebook Page inbox, not a personal Facebook profile inbox.
- GitHub Actions runs tests; it is not a 24/7 web server.
- Free hosting and free AI quotas can change, sleep, throttle, or run out. Instant replies and 24/7 availability cannot be guaranteed on free tiers.
- Meta may require app review and permissions before people outside the app's test roles can use it.
- Never use the bot to impersonate a person or hide that a reply is automated.
