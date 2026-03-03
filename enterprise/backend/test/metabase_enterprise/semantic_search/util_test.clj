(ns metabase-enterprise.semantic-search.util-test
  (:require
   [clojure.test :refer :all]
   [metabase-enterprise.semantic-search.util :as semantic.u]
   [metabase.models.interface :as mi]
   [metabase.test :as mt]
   [toucan2.core :as t2]))

(deftest ^:parallel strict-map-read-test
  (testing "StrictMap allows access to provided keys"
    (let [sm (semantic.u/->StrictMap "Card" {:id 1 :collection_id 42})]
      (is (= 1 (get sm :id)))
      (is (= 42 (:collection_id sm)))))

  (testing "StrictMap returns nil for keys explicitly set to nil"
    (let [sm (semantic.u/->StrictMap "Card" {:id 1 :collection_id nil})]
      (is (nil? (:collection_id sm)))))

  (testing "StrictMap throws on access to missing keys"
    (let [sm (semantic.u/->StrictMap "Card" {:id 1 :collection_id 42})]
      (is (thrown-with-msg?
           clojure.lang.ExceptionInfo
           #"StrictMap for Card: key :dataset_query is not available"
           (get sm :dataset_query)))
      (is (thrown-with-msg?
           clojure.lang.ExceptionInfo
           #"StrictMap for Card: key :foo is not available"
           (:foo sm))))))

(deftest ^:parallel strict-map-operations-test
  (testing "StrictMap supports contains?"
    (let [sm (semantic.u/->StrictMap "Card" {:id 1 :collection_id 42})]
      (is (contains? sm :id))
      (is (not (contains? sm :foo)))))

  (testing "StrictMap supports count"
    (is (= 2 (count (semantic.u/->StrictMap "Card" {:id 1 :collection_id 42})))))

  (testing "StrictMap supports assoc"
    (let [sm  (semantic.u/->StrictMap "Card" {:id 1})
          sm' (assoc sm :collection_id 99)]
      (is (= 99 (:collection_id sm')))))

  (testing "StrictMap supports dissoc"
    (let [sm  (semantic.u/->StrictMap "Card" {:id 1 :collection_id 42})
          sm' (dissoc sm :collection_id)]
      (is (thrown-with-msg?
           clojure.lang.ExceptionInfo
           #"key :collection_id is not available"
           (:collection_id sm'))))))

(deftest ^:parallel strict-instance-test
  (testing "strict-instance creates a Toucan2 instance with proper model dispatch"
    (let [inst (semantic.u/strict-instance :model/Card {:id 1 :collection_id 42})]
      (is (= :model/Card (t2/model inst)))
      (is (= 42 (:collection_id inst)))))

  (testing "strict-instance throws on access to unprovisioned fields"
    (let [inst (semantic.u/strict-instance :model/Card {:id 1 :collection_id 42})]
      (is (thrown-with-msg?
           clojure.lang.ExceptionInfo
           #"key :dataset_query is not available"
           (:dataset_query inst))))))

(deftest strict-instance-can-read-card-test
  (mt/with-test-user :crowberto
    (testing "Card can-read? works with strict-instance (only needs :collection_id)"
      (is (true? (mi/can-read? (semantic.u/strict-instance :model/Card {:id 1 :collection_id nil})))))))

(deftest strict-instance-can-read-dashboard-test
  (mt/with-test-user :crowberto
    (testing "Dashboard can-read? works with strict-instance (only needs :collection_id)"
      (is (true? (mi/can-read? (semantic.u/strict-instance :model/Dashboard {:id 1 :collection_id nil})))))))

(deftest strict-instance-can-read-collection-test
  (mt/with-test-user :crowberto
    (testing "Collection can-read? works with strict-instance"
      (is (true? (mi/can-read?
                  (semantic.u/strict-instance :model/Collection
                                              {:id        1
                                               :namespace nil
                                               :type      nil
                                               :metabase.collections.models.collection.root/is-root? false})))))))

(deftest strict-instance-can-read-table-test
  (mt/with-test-user :crowberto
    (testing "Table can-read? works with strict-instance"
      (is (true? (mi/can-read?
                  (semantic.u/strict-instance :model/Table
                                              {:id            (mt/id :orders)
                                               :db_id         (mt/id)
                                               :is_published  nil
                                               :collection_id nil})))))))

(deftest strict-instance-can-read-database-test
  (mt/with-test-user :crowberto
    (testing "Database can-read? works with 2-arity (no instance needed)"
      (is (true? (mi/can-read? :model/Database (mt/id)))))))
