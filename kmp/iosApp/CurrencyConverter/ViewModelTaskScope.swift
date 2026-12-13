//
//  ViewModelTaskScope.swift
//  CurrencyConverter
//
//  Created by Stefan Bayne on 12/13/26.
//

import Foundation

/// Owns main-actor feature tasks and requests cancellation when released.
/// Call cancelAll() at the feature's explicit lifecycle boundary. The scope can be reused afterward.
/// Operations and callbacks must capture their ViewModel weakly to allow it to be released.
@MainActor
final class ViewModelTaskScope {
    private var tasks: [UUID: Task<Void, Never>] = [:]

    /// Registers work immediately and removes its handle when the operation finishes.
    /// Each task runs independently, so a failed operation does not cancel other scoped work.
    fileprivate func launch(
        operation: @escaping @MainActor () async -> Void
    ) -> Task<Void, Never> {
        let id = UUID()
        let task = Task { @MainActor [weak self] in
            defer { self?.tasks.removeValue(forKey: id) }
            guard !Task<Never, Never>.isCancelled else { return }
            await operation()
        }
        tasks[id] = task
        return task
    }

    /// Requests cancellation without awaiting completion, then permits new work to be launched.
    func cancelAll() {
        let activeTasks = tasks.values
        tasks.removeAll()
        for task in activeTasks {
            task.cancel()
        }
    }

    deinit {
        for task in tasks.values {
            task.cancel()
        }
    }
}

extension Task where Success == Void, Failure == Never {
    /// Starts main-actor work owned by a feature scope and returns an individually cancellable handle.
    /// The caller owns cancellation handling within the operation.
    @MainActor
    @discardableResult
    static func scoped(
        to scope: ViewModelTaskScope,
        operation: @escaping @MainActor () async -> Void
    ) -> Task<Void, Never> {
        scope.launch(operation: operation)
    }

    /// Delivers a result or an ordinary error on the main actor while the task remains active.
    /// CancellationError and errors from a cancelled task skip both callbacks.
    /// Work that blocks must still provide its own background execution and cancellation bridge.
    @MainActor
    @discardableResult
    static func scoped<Value>(
        to scope: ViewModelTaskScope,
        operation: @escaping @MainActor () async throws -> Value,
        onSuccess: @escaping @MainActor (Value) -> Void,
        onFailure: @escaping @MainActor (any Error) -> Void
    ) -> Task<Void, Never> {
        scope.launch {
            do {
                let value = try await operation()
                try Task<Never, Never>.checkCancellation()
                onSuccess(value)
            } catch {
                guard !Task<Never, Never>.isCancelled, !(error is CancellationError) else { return }
                onFailure(error)
            }
        }
    }
}
