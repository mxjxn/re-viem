(ns re-viem.core
  "Thin CLJS wrappers around viem.
   Provides client creation, contract interaction, encoding/decoding utilities.
   JS interop into viem — no web3.js dependency."
  (:require ["viem" :as viem]
            ["viem/chains" :as chains]))

;; ── Clients ──────────────────────────────────────────────────

(defn create-public-client
  "Creates a public (read-only) client for a given chain."
  [chain-key rpc-url]
  (viem/createPublicClient
   (clj->js {:chain (aget chains chain-key)
             :transport (viem/http rpc-url)})))

(defn create-wallet-client
  "Creates a wallet client from a browser provider (e.g. window.ethereum)."
  [chain-key provider]
  (viem/createWalletClient
   (clj->js {:chain (aget chains chain-key)
             :transport (viem/custom provider)})))

;; ── Contract interaction ─────────────────────────────────────

(defn get-contract
  "Creates a contract instance bound to a client."
  [client address abi]
  (viem/getContract
   (clj->js {:address address
             :abi (clj->js abi)
             :client client})))

(defn read-contract!
  "Reads a view/pure function from a contract. Returns a promise."
  [client {:keys [address abi fn-name args]}]
  (viem/readContract
   (clj->js {:address address
             :abi (clj->js abi)
             :functionName fn-name
             :args (when args (to-array args))
             :client client})))

(defn write-contract!
  "Writes to a contract (requires wallet client). Returns a promise resolving to tx hash."
  [client {:keys [address abi fn-name args account]}]
  (viem/writeContract
   (clj->js {:address address
             :abi (clj->js abi)
             :functionName fn-name
             :args (when args (to-array args))
             :account account
             :client client})))

;; ── Transaction helpers ─────────────────────────────────────

(defn wait-for-tx-receipt
  "Waits for a transaction to be confirmed. Returns receipt promise."
  [client tx-hash]
  (viem/waitForTransactionReceipt
   (clj->js {:client client
             :hash tx-hash})))

(defn get-balance
  "Gets native token balance for an address."
  [client address]
  (.then (viem/getBalance (clj->js {:client client :address address}))
         (fn [balance] (js->clj balance :keywordize-keys true))))

(defn get-block-number
  "Gets current block number."
  [client]
  (.then (viem/getBlockNumber (clj->js {:client client}))
         (fn [n] (js->clj n :keywordize-keys true))))

;; ── Encoding / Decoding ─────────────────────────────────────

(defn parse-abi
  "Parses a human-readable ABI string into viem ABI format."
  [abi-str]
  (viem/parseAbi (to-array (.split abi-str "\n"))))

(defn decode-event-log
  "Decodes an event log given ABI, event name, and raw log data."
  [abi event-name log]
  (js->clj (viem/decodeEventLog
            (clj->js {:abi (clj->js abi)
                      :eventName event-name
                      :topics (.-topics log)
                      :data (.-data log)}))
           :keywordize-keys true))

(defn encode-function-data
  "Encodes function call data for a contract."
  [{:keys [abi fn-name args]}]
  (viem/encodeFunctionData
   (clj->js {:abi (clj->js abi)
             :functionName fn-name
             :args (when args (to-array args))})))

;; ── Utilities ────────────────────────────────────────────────

(defn format-ether
  "Formats wei value to ether string."
  [value]
  (viem/formatEther value))

(defn parse-ether
  "Parses ether string/value to wei bigint."
  [value]
  (viem/parseEther value))

(defn is-address?
  "Checks if a string is a valid Ethereum address."
  [addr]
  (viem/isAddress addr))

(defn checksum-address
  "Returns EIP-55 checksummed address."
  [addr]
  (viem/checksumAddress addr))

(defn keccak256
  "Keccak256 hash of hex or bytes input."
  [value]
  (viem/keccak256 value))
