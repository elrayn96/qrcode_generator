package firebase

import (
	"cloud.google.com/go/firestore"
	"context"
	"crypto/sha256"
	"encoding/hex"
	"errors"
	"reflect"
	"time"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/admin"
	"google.golang.org/api/iterator"
	"google.golang.org/grpc/codes"
	"google.golang.org/grpc/status"
)

func digest(value string) string { h := sha256.Sum256([]byte(value)); return hex.EncodeToString(h[:]) }

type keyIndex struct { Owner string; KeyID string }

func load[T any](tx *firestore.Transaction, col *firestore.CollectionRef, limit int) (map[string]T, error) {
	result := map[string]T{}
	it := tx.Documents(col.Limit(limit+1))
	defer it.Stop()
	for {
		snap, err := it.Next()
		if err == iterator.Done { return result, nil }
		if err != nil { return nil, err }
		if len(result) >= limit { return nil, errors.New("resource limit exceeded") }
		var v T
		if err = snap.DataTo(&v); err != nil { return nil, err }
		result[snap.Ref.ID] = v
	}
}

func clone[T any](m map[string]T) map[string]T { n := make(map[string]T,len(m)); for k,v := range m { n[k]=v }; return n }

func syncMap[T any](tx *firestore.Transaction, col *firestore.CollectionRef, before, after map[string]T) error {
	for id := range before { if _, ok := after[id]; !ok { if err := tx.Delete(col.Doc(id)); err != nil { return err } } }
	for id,v := range after { if old,ok:=before[id]; !ok || !reflect.DeepEqual(old,v) { if err:=tx.Set(col.Doc(id),v); err!=nil { return err } } }
	return nil
}

func (c *Client) Update(ctx context.Context, uid string, fn func(*admin.State) error) error {
	owner := digest(uid)
	root := c.DB.Collection("gateway_owners_v2").Doc(owner)
	return c.DB.RunTransaction(ctx, func(ctx context.Context, tx *firestore.Transaction) error {
		_, err := tx.Get(root)
		fresh := status.Code(err)==codes.NotFound
		if err!=nil && !fresh { return err }
		var s admin.State
		p,a,k,u := root.Collection("projects"),root.Collection("applications"),root.Collection("keys"),root.Collection("usage")
		if s.Projects,err=load[admin.Project](tx,p,100);err!=nil{return err}
		if s.Applications,err=load[admin.Application](tx,a,100);err!=nil{return err}
		if s.Keys,err=load[admin.Key](tx,k,200);err!=nil{return err}
		if s.Usage,err=load[admin.Usage](tx,u,100);err!=nil{return err}
		if fresh {
			_, err=tx.Get(c.DB.Collection("gateway_owners").Doc(owner))
			if err==nil { return errors.New("legacy owner requires migration") }
			if status.Code(err)!=codes.NotFound { return err }
		}
		bp,ba,bk,bu := clone(s.Projects),clone(s.Applications),clone(s.Keys),clone(s.Usage)
		if err=fn(&s);err!=nil{return err}
		if err=syncMap(tx,p,bp,s.Projects);err!=nil{return err}
		if err=syncMap(tx,a,ba,s.Applications);err!=nil{return err}
		if err=syncMap(tx,k,bk,s.Keys);err!=nil{return err}
		if err=syncMap(tx,u,bu,s.Usage);err!=nil{return err}
		for id,key:=range bk { if _,ok:=s.Keys[id];!ok { if err=tx.Delete(c.DB.Collection("gateway_key_index").Doc(key.Hash));err!=nil{return err} } }
		for id,key:=range s.Keys { if _,ok:=bk[id];!ok { if err=tx.Create(c.DB.Collection("gateway_key_index").Doc(key.Hash),keyIndex{owner,id});err!=nil{return err} } }
		if fresh || !reflect.DeepEqual(bp,s.Projects) || !reflect.DeepEqual(ba,s.Applications) || !reflect.DeepEqual(bk,s.Keys) || !reflect.DeepEqual(bu,s.Usage) { return tx.Set(root,map[string]any{"updatedAt":firestore.ServerTimestamp}) }
		return nil
	})
}

// Reserve checks live state and consumes daily quota in the same transaction.
func (c *Client) Reserve(ctx context.Context, secret, permission, origin, addr, pkg, fingerprint string) (int, time.Duration) {
	result := 503
	var retry time.Duration
	err := c.DB.RunTransaction(ctx,func(ctx context.Context,tx *firestore.Transaction) error {
		result=503; retry=0
		snap,err:=tx.Get(c.DB.Collection("gateway_key_index").Doc(digest(secret)))
		if status.Code(err)==codes.NotFound {result=401;return nil};if err!=nil{return err}
		var idx keyIndex;if err=snap.DataTo(&idx);err!=nil{return err}
		root:=c.DB.Collection("gateway_owners_v2").Doc(idx.Owner)
		snap,err=tx.Get(root.Collection("keys").Doc(idx.KeyID));if status.Code(err)==codes.NotFound{result=401;return nil};if err!=nil{return err}
		var key admin.Key;if err=snap.DataTo(&key);err!=nil{return err}
		snap,err=tx.Get(root.Collection("applications").Doc(key.ApplicationID));if status.Code(err)==codes.NotFound{result=401;return nil};if err!=nil{return err}
		var app admin.Application;if err=snap.DataTo(&app);err!=nil{return err}
		if key.Revoked {result=401;return nil}
		if !admin.Authorized(key,app,secret,permission,origin,addr,pkg,fingerprint){result=403;return nil}
		ref:=root.Collection("usage").Doc(app.ID)
		var usage admin.Usage
		snap,err=tx.Get(ref);if err==nil{if err=snap.DataTo(&usage);err!=nil{return err}}else if status.Code(err)!=codes.NotFound{return err}
		var accepted bool
		usage,retry,accepted=admin.Admit(usage,time.Now())
		if !accepted{result=429;return nil}
		result=200;return tx.Set(ref,usage)
	})
	if err!=nil{return 503,time.Second};return result,retry
}
