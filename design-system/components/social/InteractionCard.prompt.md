The core unit of the feed — header (avatar + handle + time), body (review text and/or book), footer (Hype / Discuss / Share).

```jsx
<InteractionCard
  user={{ name: 'Mira Okafor', handle: '@mirareads', live: true }}
  timestamp="2h"
  body="Finished at 3am. No regrets."
  book={{ title: 'The Ash Alphabet', author: 'R. Vance', rating: 5 }}
  tags={['#Romantasy', '#YALit']}
  hypeCount={1284} commentCount={92}
/>
```
