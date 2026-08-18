Temporary overlay with the brand's 20px backdrop-blur glass scrim so the feed stays visible behind it. Positioned absolutely — its parent needs `position: relative`.

```jsx
<Dialog open={open} onClose={close} title="Join the sprint?" footer={<Button>Join</Button>}>60 minutes, 12 readers.</Dialog>
```
