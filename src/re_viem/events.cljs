(ns re-viem.events
  "re-frame events for viem client lifecycle and contract management."
  (:require [re-frame.core :as rf]
            [re-viem.core :as core]))

;; ── DB events ────────────────────────────────────────────────

(rf/reg-event-db
 ::initialized
 (fn [db [_ client]]
   (assoc db :viem/client client)))

(rf/reg-event-db
 ::wallet-connected
 (fn [db [_ {:keys [account chain-id]}]]
   (-> db
       (assoc :viem/account account)
       (assoc :viem/chain-id chain-id)
       (assoc :viem/connected? true))))

(rf/reg-event-db
 ::wallet-disconnected
 (fn [db _]
   (-> db
       (dissoc :viem/account :viem/chain-id)
       (assoc :viem/connected? false))))

(rf/reg-event-db
 ::chain-changed
 (fn [db [_ chain-id]]
   (assoc db :viem/chain-id chain-id)))

;; ── FX events ────────────────────────────────────────────────

(rf/reg-event-fx
 ::init
 (fn [{:keys [db]} [_ {:keys [chain-key rpc-url]}]]
   (let [client (core/create-public-client chain-key rpc-url)]
     {:db (assoc db :viem/client client)
      :dispatch [::initialized client]})))
