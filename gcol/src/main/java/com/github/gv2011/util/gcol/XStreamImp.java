package com.github.gv2011.util.gcol;

import static com.github.gv2011.util.CollectionUtils.closeableIterator;
import static com.github.gv2011.util.CollectionUtils.closeableSpliterator;
import static com.github.gv2011.util.CollectionUtils.simpleHolder;

import java.util.Comparator;
import java.util.Spliterator;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import java.util.stream.Collector;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.gv2011.util.CloseableIterator;
import com.github.gv2011.util.CloseableSpliterator;
import com.github.gv2011.util.Comparison;
import com.github.gv2011.util.Holder;
import com.github.gv2011.util.XStream;
import com.github.gv2011.util.icol.Opt;

final class XStreamImp<T> implements XStream<T> {

    @SuppressWarnings("unused")
    private static final Logger LOG = LoggerFactory.getLogger(XStreamImp.class);

    static <E> XStream<E> xStream(final Stream<E> s){
      if(s instanceof XStreamImp) return (XStreamImp<E>)s;
      else return wrap(s);
    }

    static <E> XStream<E> pStream(final Stream<E> s){
      return xStream(s).parallel();
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static <E> XStream<E> wrap(final Stream<E> s){
      return XStream.class.isInstance(s) ? (XStream) s : new XStreamImp<>(s);
    }

    private final Stream<T> delegate;

    private XStreamImp(final Stream<T> delegate) {
      assert !(delegate instanceof XStream);
      this.delegate = delegate;
    }

    @Override
    public CloseableIterator<T> iterator() {
      return closeableIterator(delegate.iterator(), this::close);
    }

    @Override
    public CloseableSpliterator<T> spliterator() {
      return closeableSpliterator(delegate.spliterator(), this::close);
    }

    @Override
    public boolean isParallel() {
      return delegate.isParallel();
    }

    @Override
    public void close() {
      delegate.close();
    }

    @Override
    public XStream<T> sequential() {
      return isParallel() ? wrap(delegate.sequential()) : this;
    }

    @Override
    public XStream<T> parallel() {
      return isParallel() ? this : wrap(delegate.parallel());
    }

    @Override
    public XStream<T> unordered() {
      return wrap(delegate.unordered());
    }

    @Override
    public XStream<T> onClose(final Runnable closeHandler) {
      return wrap(delegate.onClose(closeHandler));
    }

    @Override
    public XStream<T> filter(final Predicate<? super T> predicate) {
      return wrap(delegate.filter(predicate));
    }

    @Override
    public <R> XStream<R> map(final Function<? super T, ? extends R> mapper) {
      return wrap(delegate.map(mapper));
    }

    @Override
    public IntStream mapToInt(final ToIntFunction<? super T> mapper) {
      return delegate.mapToInt(mapper);
    }

    @Override
    public LongStream mapToLong(final ToLongFunction<? super T> mapper) {
      return delegate.mapToLong(mapper);
    }

    @Override
    public DoubleStream mapToDouble(final ToDoubleFunction<? super T> mapper) {
      return delegate.mapToDouble(mapper);
    }

    @Override
    public <R> XStream<R> flatMap(final Function<? super T, ? extends Stream<? extends R>> mapper) {
      return wrap(delegate.flatMap(mapper));
    }

    @Override
    public IntStream flatMapToInt(final Function<? super T, ? extends IntStream> mapper) {
      return delegate.flatMapToInt(mapper);
    }

    @Override
    public LongStream flatMapToLong(final Function<? super T, ? extends LongStream> mapper) {
      return delegate.flatMapToLong(mapper);
    }

    @Override
    public DoubleStream flatMapToDouble(final Function<? super T, ? extends DoubleStream> mapper) {
      return delegate.flatMapToDouble(mapper);
    }

    @Override
    public XStream<T> distinct() {
      return wrap(delegate.distinct());
    }

    @Override
    public XStream<T> sorted() {
      return wrap(delegate.sorted(Comparison.objectComparator()));
    }

    @Override
    public XStream<T> sorted(final Comparator<? super T> comparator) {
      return wrap(delegate.sorted(comparator));
    }

    @Override
    public XStream<T> peek(final Consumer<? super T> action) {
      return wrap(delegate.peek(action));
    }

    @Override
    public XStream<T> limit(final long maxSize) {
      return wrap(delegate.limit(maxSize));
    }

    @Override
    public XStream<T> skip(final long n) {
      return wrap(delegate.skip(n));
    }

    @Override
    public void forEach(final Consumer<? super T> action) {
      try{delegate.forEach(action);}
      finally{close();}
    }

    @Override
    public void forEachOrdered(final Consumer<? super T> action) {
      try{delegate.forEachOrdered(action);}
      finally{close();}
    }

    @Override
    public Object[] toArray() {
      try{return delegate.toArray();}
      finally{close();}
    }

    @Override
    public <A> A[] toArray(final IntFunction<A[]> generator) {
      try{return delegate.toArray(generator);}
      finally{close();}
    }

    @Override
    public T reduce(final T identity, final BinaryOperator<T> accumulator) {
      try{return delegate.reduce(identity, accumulator);}
      finally{close();}
    }

    @Override
    public Opt<T> tryReduce(final BinaryOperator<T> accumulator) {
      try{return Opt.ofOptional(delegate.reduce(accumulator));}
      finally{close();}
    }

    @Override
    public <U> U reduce(
      final U identity, final BiFunction<U, ? super T, U> accumulator, final BinaryOperator<U> combiner
    ) {
      try{return delegate.reduce(identity, accumulator, combiner);}
      finally{close();}
    }

    @Override
    public <R> R collect(
      final Supplier<R> supplier, final BiConsumer<R, ? super T> accumulator, final BiConsumer<R, R> combiner
    ) {
      try{return delegate.collect(supplier, accumulator, combiner);}
      finally{close();}
    }

    @Override
    public <R, A> R collect(final Collector<? super T, A, R> collector) {
      try{return delegate.collect(collector);}
      finally{close();}
    }

    @Override
    public Opt<T> tryGetMin(final Comparator<? super T> comparator) {
      try{return Opt.ofOptional(delegate.min(comparator));}
      finally{close();}
    }

    @Override
    public Opt<T> tryGetMax(final Comparator<? super T> comparator) {
      try{return Opt.ofOptional(delegate.max(comparator));}
      finally{close();}
    }

    @Override
    public long count() {
      try{return delegate.count();}
      finally{close();}
    }

    @Override
    public boolean anyMatch(final Predicate<? super T> predicate) {
      try{return delegate.anyMatch(predicate);}
      finally{close();}
    }

    @Override
    public boolean allMatch(final Predicate<? super T> predicate) {
      try{return delegate.allMatch(predicate);}
      finally{close();}
    }

    @Override
    public boolean noneMatch(final Predicate<? super T> predicate) {
      try{return delegate.noneMatch(predicate);}
      finally{close();}
    }

    @Override
    public Opt<T> tryFindFirst() {
      try{return Opt.ofOptional(delegate.findFirst());}
      finally{close();}
    }

    @Override
    public Opt<T> tryFindLast() {
      final Spliterator<T> spliterator = delegate.spliterator();
      if(!spliterator.hasCharacteristics(Spliterator.ORDERED)) {
        return tryFindAny();
      }
      else{
        while(spliterator.trySplit()!=null){};
        Holder<T> last = simpleHolder();
        while(spliterator.tryAdvance(last::set)){};
        return last.tryGet();
      }
    }

    @Override
    public Opt<T> tryFindAny() {
      try{return Opt.ofOptional(delegate.findAny());}
      finally{close();}
    }

    @Override
    public <E> XStream<E> filter(final Class<E> clazz) {
      return wrap(
        delegate
        .filter(e->clazz.isInstance(e))
        .map(e->clazz.cast(e))
      );
    }

    @Override
    public <R> XStream<R> flatOpt(final Function<? super T, ? extends Opt<? extends R>> mapper) {
      return wrap(
        delegate.map(mapper).filter(Opt::isPresent).map(Opt::get)
      );
    }

    @Override
    public XStream<T> concat(final Stream<? extends T> other) {
      return wrap(Stream.concat(delegate, other));
    }

    @Override
    public XStream<T> takeWhile(Predicate<? super T> predicate) {
      return wrap(delegate.takeWhile(predicate));
    }

    @Override
    public XStream<T> dropWhile(Predicate<? super T> predicate) {
      return wrap(delegate.dropWhile(predicate));
    }
  }
