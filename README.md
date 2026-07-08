# re-viem

re-frame effects for viem-based blockchain interaction in ClojureScript.

A lean, modern replacement for `district0x/re-frame-web3-fx` — same effect-based architecture, but powered by [viem](https://viem.sh) instead of web3.js.

## Why?

- **315 npm deps** → **10 npm deps** (viem replaces web3.js)
- **No transitive JS dependency chain** — drastically reduced supply chain attack surface
- **Modern API** — viem supports EIP-6963, multi-chain, typed data, etc.
- **CLJ/CLJS data all the way down** — `:keywordize-keys true` everywhere, no JS interop leakage

## Architecture

```
Your app (re-frame events/effects)
    ↓
re-viem.effects   — :viem/call, :viem/send, :viem/get-balances, :viem/watch-blocks
    ↓
re-viem.core      — thin CLJS wrappers around viem (createPublicClient, readContract, writeContract, etc.)
    ↓
viem (npm)        — the actual blockchain library
```

## Effects API

### `:viem/call` — Read contract state
```clojure
{:viem/call {:client client
             :fns [{:address "0x..."
                    :abi ["function balanceOf(address) view returns (uint256)"]
                    :fn-name "balanceOf"
                    :args ["0x..."]
                    :on-success [:got-balance]
                    :on-error [:call-failed]}]}}
```

### `:viem/send` — Write to a contract
```clojure
{:viem/send {:client wallet-client
             :fns [{:address "0x..."
                    :abi ["function approve(address,uint256)"]
                    :fn-name "approve"
                    :args ["0x...", 100]
                    :account "0x..."
                    :on-tx-hash [:tx-sent]
                    :on-tx-success [:tx-confirmed]
                    :on-tx-error [:tx-failed]}]}}
```

### `:viem/get-balances` — Native token balances
```clojure
{:viem/get-balances {:client client
                     :addresses [{:address "0x..." :on-success [:got-balance]}]}}
```

### `:viem/watch-blocks` — Block polling
```clojure
{:viem/watch-blocks {:client client
                     :id :my-watcher
                     :on-success [:new-block]
                     :interval-ms 12000}}
```

## Core API

```clojure
(require '[re-viem.core :as viem])

;; Create clients
(def client (viem/create-public-client :base "https://mainnet.base.org"))
(def wallet (viem/create-wallet-client :base js/window.ethereum))

;; Read contracts
(viem/read-contract! client {:address "0x..." :abi abi :fn-name "balanceOf" :args ["0x..."]})

;; Write contracts
(viem/write-contract! wallet {:address "0x..." :abi abi :fn-name "approve" :args ["0x...", 100] :account "0x..."})

;; Encoding
(viem/encode-function-data {:abi abi :fn-name "transfer" :args ["0x...", 100]})
(viem/decode-event-log abi "Transfer" log)

;; Utilities
(viem/format-ether 1000000000000000000n)  ;; "1"
(viem/parse-ether "1")                     ;; 1000000000000000000n
(viem/checksum-address "0xd8da6bf26964af9d7eed9e03e53415d37aa96045")
```

## Comparison with district0x

| | district0x | re-viem |
|---|---|---|
| Blockchain lib | web3.js 1.x | viem 2.x |
| npm dependencies | 315 | 10 |
| Build tool | figwheel/cljsbuild | shadow-cljs |
| State management | mount + re-frame | re-frame |
| Effect namespace | `:web3/call`, `:web3/send` | `:viem/call`, `:viem/send` |
| JS interop | callbacks | promises |

## Development

```bash
npm install
npx shadow-cljs watch example   # browser app at localhost:8080
```

## Testing

```bash
npx shadow-cljs compile test
node out/test.js
```

## License

MIT
