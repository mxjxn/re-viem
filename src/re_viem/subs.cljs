(ns re-viem.subs
  "re-frame subscriptions for viem state."
  (:require [re-frame.core :refer [reg-sub]]))

(reg-sub
 :viem/client
 :-> :viem/client)

(reg-sub
 :viem/account
 :-> :viem/account)

(reg-sub
 :viem/chain-id
 :-> :viem/chain-id)

(reg-sub
 :viem/connected?
 :-> :viem/connected?)

(reg-sub
 :viem/contracts
 :-> :viem/contracts)

(reg-sub
 :viem/contract
 (fn [db [_ contract-key]]
   (get-in db [:viem/contracts contract-key])))
