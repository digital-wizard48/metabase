(ns metabase-enterprise.semantic-search.util
  (:require
   [metabase-enterprise.semantic-search.db.datasource :as semantic.db.datasource]
   [metabase.premium-features.core :as premium-features]
   [next.jdbc :as jdbc]
   [next.jdbc.result-set :as jdbc.rs]
   [toucan2.core :as t2]))

(set! *warn-on-reflection* true)

(defn table-exists?
  "Does the table-name exist in pgvector DB's information_schema.tables?"
  [pgvector table-name]
  (-> (jdbc/execute-one! pgvector
                         ["SELECT exists (select 1 FROM information_schema.tables WHERE table_name = ?) table_exists"
                          table-name]
                         {:builder-fn jdbc.rs/as-unqualified-lower-maps})
      (:table_exists false)))

(defn semantic-search-available?
  "Predicate to check whether semantic search is available on the instance."
  []
  (and (string? (not-empty semantic.db.datasource/db-url))
       (premium-features/has-feature? :semantic-search)))

(deftype StrictMap [model-name ^clojure.lang.IPersistentMap m]
  clojure.lang.ILookup
  (valAt [_ k]
    (if (contains? m k)
      (get m k)
      (throw (ex-info (str "StrictMap for " model-name ": key " k " is not available."
                           " Available keys: " (set (keys m)))
                      {:model     model-name
                       :key       k
                       :available (set (keys m))}))))
  (valAt [_this k _not-found]
    ;; can-read? code uses (get instance :key) which calls 2-arity valAt.
    ;; We still want to be strict: if the key is missing from our known set, it's an error.
    ;; `not-found` should only be returned for keys we explicitly provided as nil.
    (if (contains? m k)
      (get m k)
      (throw (ex-info (str "StrictMap for " model-name ": key " k " is not available."
                           " Available keys: " (set (keys m)))
                      {:model     model-name
                       :key       k
                       :available (set (keys m))}))))

  clojure.lang.Associative
  (containsKey [_ k]
    (contains? m k))
  (entryAt [_ k]
    (when (contains? m k)
      (clojure.lang.MapEntry/create k (get m k))))
  (assoc [_ k v]
    (StrictMap. model-name (assoc m k v)))

  clojure.lang.Seqable
  (seq [_]
    (seq m))

  clojure.lang.Counted
  (count [_]
    (count m))

  clojure.lang.IPersistentCollection
  (cons [_ o]
    (StrictMap. model-name (conj m o)))
  (empty [_]
    (StrictMap. model-name (empty m)))
  (equiv [_ o]
    (and (instance? StrictMap o)
         (= m (.m ^StrictMap o))))

  clojure.lang.IPersistentMap
  (without [_ k]
    (StrictMap. model-name (dissoc m k)))

  java.lang.Iterable
  (iterator [_]
    (.iterator ^java.lang.Iterable m))

  Object
  (toString [_]
    (str "#StrictMap[" model-name "] " (pr-str m))))

(defn strict-instance
  "Build a Toucan2 instance of `t2-model` backed by a [[StrictMap]] that throws on access to keys not present in `m`.

  This is used to avoid fetching full model instances from the database when we only need a subset of fields for
  permission checks. If `can-read?` (or any other code) ever accesses a field that wasn't provided, an exception is
  thrown instead of silently returning nil — making maintenance safe."
  [t2-model m]
  (t2/instance t2-model (->StrictMap (name t2-model) m)))
