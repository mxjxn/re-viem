(ns re-viem.core-test
  (:require ["viem" :as viem]
            [cljs.spec.alpha :as s]
            [cljs.test :refer-macros [deftest is]]
            [clojure.string :as str]
            [re-viem.core :as core]
            [re-viem.spec]))

(deftest utility-functions-test
  (let [wei (core/parse-ether "1")
        addr "0x52908400098527886E0F7030069857D2E4169EE7"]
    (is (= "1" (core/format-ether wei)))
    (is (core/is-address? addr))
    (is (= addr (core/checksum-address (str/lower-case addr))))
    (is (= 66 (count (core/keccak256 "0x1234"))))))

(deftest encoding-functions-test
  (let [abi ["function transfer(address,uint256)"]
        encoded (core/encode-function-data {:abi abi
                                            :fn-name "transfer"
                                            :args ["0x52908400098527886E0F7030069857D2E4169EE7" 1]})
        parsed (core/parse-abi "function transfer(address,uint256)")]
    (is (str/starts-with? encoded "0xa9059cbb"))
    (is (array? parsed))))

(deftest contract-helper-shapes-test
  (let [client {}
        contract (core/get-contract client "0x52908400098527886E0F7030069857D2E4169EE7" ["function decimals() view returns (uint8)"])]
    (is (some? contract))
    (is (some? (.-read contract)))))

(deftest client-and-transport-wrappers-test
  (let [captured (atom nil)]
    (with-redefs [viem/http (fn [rpc-url] #js {:rpc-url rpc-url})
                  viem/createPublicClient (fn [opts] (reset! captured (js->clj opts :keywordize-keys true)) #js {:kind "public"})]
      (let [client (core/create-public-client "base" "https://mainnet.base.org")]
        (is (= "public" (.-kind client)))
        (is (= "https://mainnet.base.org" (get-in @captured [:transport :rpc-url])))))))

(deftest contract-call-wrappers-test
  (let [captured (atom {})]
    (with-redefs [viem/readContract (fn [opts] (swap! captured assoc :read (js->clj opts :keywordize-keys true)) (js/Promise.resolve 1))
                  viem/writeContract (fn [opts] (swap! captured assoc :write (js->clj opts :keywordize-keys true)) (js/Promise.resolve "0xhash"))
                  viem/waitForTransactionReceipt (fn [opts] (swap! captured assoc :wait (js->clj opts :keywordize-keys true)) (js/Promise.resolve #js {:status "success"}))]
      (core/read-contract! {} {:address "0x52908400098527886E0F7030069857D2E4169EE7"
                               :abi ["function decimals() view returns (uint8)"]
                               :fn-name "decimals"
                               :args ["0x52908400098527886E0F7030069857D2E4169EE7"]})
      (core/write-contract! {} {:address "0x52908400098527886E0F7030069857D2E4169EE7"
                                :abi ["function transfer(address,uint256)"]
                                :fn-name "transfer"
                                :args ["0x52908400098527886E0F7030069857D2E4169EE7" 1]
                                :account "0x52908400098527886E0F7030069857D2E4169EE7"})
      (core/wait-for-tx-receipt {} "0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
      (is (= "decimals" (get-in @captured [:read :functionName])))
      (is (= "transfer" (get-in @captured [:write :functionName])))
      (is (= "0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa" (get-in @captured [:wait :hash]))))))

(deftest spec-definitions-test
  (is (s/valid? :re-viem/address "0x52908400098527886E0F7030069857D2E4169EE7"))
  (is (s/valid? :re-viem/tx-hash "0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"))
  (is (s/valid? :re-viem/call-spec {:address "0x52908400098527886E0F7030069857D2E4169EE7"
                                    :abi ["function decimals() view returns (uint8)"]
                                    :fn-name "decimals"}))
  (is (s/valid? :re-viem/send-spec {:address "0x52908400098527886E0F7030069857D2E4169EE7"
                                    :abi ["function transfer(address,uint256)"]
                                    :fn-name "transfer"
                                    :account "0x52908400098527886E0F7030069857D2E4169EE7"})))
